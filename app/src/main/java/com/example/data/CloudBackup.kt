package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Base64
import android.util.Log
import androidx.room.InvalidationTracker
import androidx.sqlite.db.SimpleSQLiteQuery
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Pure helpers (no Android types) so they can be unit tested. */
object CloudBackupCodec {
    /** Cloud documents are limited to 1 MiB; stay well under it. */
    const val MAX_PACKED_CHARS = 900_000

    fun gzip(text: String): ByteArray {
        val bos = ByteArrayOutputStream()
        GZIPOutputStream(bos).use { it.write(text.toByteArray(Charsets.UTF_8)) }
        return bos.toByteArray()
    }

    fun gunzip(bytes: ByteArray): String =
        GZIPInputStream(ByteArrayInputStream(bytes)).use { String(it.readBytes(), Charsets.UTF_8) }

    fun pack(json: String): String = Base64.encodeToString(gzip(json), Base64.NO_WRAP)

    fun unpack(packed: String): String = gunzip(Base64.decode(packed, Base64.NO_WRAP))
}

/**
 * Keeps every personal thing a devotee creates (karma, gratitude, sankalpa, journal-like logs, mantras,
 * bookmarks, progress, badges ...) in the signed-in user's private cloud folder, and brings it all back on
 * a new install or a new phone. Preferences (Japa counters, mala, reminders ...) are handled by
 * UserRepository.backupSettings; this class covers the database.
 *
 * Rules that keep data safe:
 *  - After login we ALWAYS merge the cloud copy into the phone first (nothing local is overwritten or lost).
 *  - We upload only after that merge succeeded for this account, so an empty fresh install can never wipe a
 *    good cloud copy.
 *  - Tables that are not per-user in the database (karma, gratitude, sankalpa, my mantras, chat) belong to the
 *    account that is logged in; on logout they are uploaded, then removed from the phone so the next person
 *    never sees them. If the upload fails (offline) they are kept in a private stash file for that account.
 */
class CloudBackup(
    private val context: Context,
    private val firebase: FirebaseService,
    private val db: AppDatabase
) {
    private val tag = "CloudBackup"
    private val meta = context.getSharedPreferences("cloud_backup_meta", Context.MODE_PRIVATE)

    private data class Spec(
        val section: String,
        val table: String,
        val userCol: String?,           // null = table is not per-user, belongs to the logged-in account
        val keyCols: List<String>,      // natural key used to avoid duplicates on merge
        val dropId: Boolean,            // auto-generated id column is not copied
        val newerCol: String? = null    // if set, a cloud row replaces a local one when its value is higher
    )

    private val specs = listOf(
        Spec("karma", "karma_logs", null, listOf("date", "deed", "timestamp"), true),
        Spec("gratitude", "gratitude_logs", null, listOf("date", "content", "timestamp"), true),
        Spec("sankalpa", "sankalpa_logs", null, listOf("intention", "date", "timestamp"), true),
        Spec("mantras", "favorite_mantras", null, listOf("title", "content"), true),
        Spec("chat", "chat_messages", null, listOf("sender", "content", "timestamp"), true),
        Spec("bookmarks", "bookmarked_articles", "userId", listOf("userId", "articleId"), false),
        Spec("favorites", "user_favorites", "userId", listOf("userId", "targetId", "type"), true),
        Spec("reading", "reading_progress", "userId", listOf("userId", "articleId"), false, "lastUpdated"),
        Spec("sadhana_profile", "sadhana_profiles", "userId", listOf("userId"), false, "updatedAt"),
        Spec("sadhana_logs", "sadhana_activity_logs", "userId", listOf("userId", "date", "activityType", "referenceId", "timestamp"), true),
        Spec("badges", "sadhana_badges", "userId", listOf("userId", "badgeId"), false)
    )

    private val accountTables = specs.filter { it.userCol == null }.map { it.table }

    private fun clean(email: String) = email.trim().lowercase()

    // ---------- export ----------

    private fun cursorRow(c: Cursor): JSONObject {
        val o = JSONObject()
        for (i in 0 until c.columnCount) {
            val name = c.getColumnName(i)
            when (c.getType(i)) {
                Cursor.FIELD_TYPE_INTEGER -> o.put(name, c.getLong(i))
                Cursor.FIELD_TYPE_FLOAT -> o.put(name, c.getDouble(i))
                Cursor.FIELD_TYPE_STRING -> o.put(name, c.getString(i))
                else -> o.put(name, JSONObject.NULL)
            }
        }
        return o
    }

    private fun exportSpec(spec: Spec, email: String, limit: Int): JSONArray {
        val arr = JSONArray()
        val sql = buildString {
            append("SELECT * FROM ${spec.table}")
            if (spec.userCol != null) append(" WHERE LOWER(${spec.userCol}) = ?")
            append(" ORDER BY rowid DESC LIMIT $limit")
        }
        val args: Array<Any?> = if (spec.userCol != null) arrayOf(email) else emptyArray()
        db.openHelper.readableDatabase.query(SimpleSQLiteQuery(sql, args)).use { c ->
            while (c.moveToNext()) arr.put(cursorRow(c))
        }
        return arr
    }

    /** One packed string per section for this account. Oldest rows are dropped only if a section is huge. */
    private fun exportAll(email: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (spec in specs) {
            var limit = 100_000
            var packed: String
            while (true) {
                val rows = exportSpec(spec, email, limit)
                packed = CloudBackupCodec.pack(rows.toString())
                if (packed.length <= CloudBackupCodec.MAX_PACKED_CHARS || rows.length() <= 1) break
                limit = rows.length() / 2
            }
            out[spec.section] = packed
        }
        return out
    }

    // ---------- merge ----------

    private fun columnsOf(table: String): Set<String> =
        db.openHelper.readableDatabase.query(SimpleSQLiteQuery("SELECT * FROM $table LIMIT 0")).use { it.columnNames.toSet() }

    private fun jsonValue(o: JSONObject, key: String): Any? {
        if (!o.has(key) || o.isNull(key)) return null
        return when (val v = o.get(key)) {
            is Int -> v.toLong()
            is Long -> v
            is Double -> v
            is Number -> v.toDouble()
            is Boolean -> if (v) 1L else 0L
            else -> v.toString()
        }
    }

    /** Merge rows of one section into the phone. Returns how many rows were added or updated. */
    private fun mergeSection(spec: Spec, rows: JSONArray, email: String): Int {
        val cols = columnsOf(spec.table)
        val sdb = db.openHelper.writableDatabase
        var changed = 0
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            if (spec.userCol != null && clean(row.optString(spec.userCol)) != email) continue
            val keyArgs: Array<Any?> = spec.keyCols.map { jsonValue(row, it) }.toTypedArray()
            val where = spec.keyCols.joinToString(" AND ") { "$it IS ?" }
            var existingNewer: Long? = null
            var exists = false
            val sel = "SELECT ${spec.newerCol ?: "1"} FROM ${spec.table} WHERE $where LIMIT 1"
            sdb.query(SimpleSQLiteQuery(sel, keyArgs)).use { c ->
                if (c.moveToFirst()) {
                    exists = true
                    if (spec.newerCol != null) existingNewer = c.getLong(0)
                }
            }
            val cv = ContentValues()
            for (name in cols) {
                if (spec.dropId && name == "id") continue
                when (val v = jsonValue(row, name)) {
                    null -> if (row.has(name)) cv.putNull(name)
                    is Long -> cv.put(name, v)
                    is Double -> cv.put(name, v)
                    else -> cv.put(name, v.toString())
                }
            }
            if (cv.size() == 0) continue
            if (!exists) {
                if (sdb.insert(spec.table, SQLiteDatabase.CONFLICT_IGNORE, cv) != -1L) changed++
            } else if (spec.newerCol != null) {
                val cloudNewer = (jsonValue(row, spec.newerCol) as? Number)?.toLong() ?: 0L
                if (cloudNewer > (existingNewer ?: 0L)) {
                    if (sdb.insertWithOnConflict(spec.table, null, cv, SQLiteDatabase.CONFLICT_REPLACE) != -1L) changed++
                }
            }
        }
        return changed
    }

    private fun mergeAll(sections: Map<String, String>, email: String): Int {
        var total = 0
        db.runInTransaction {
            for (spec in specs) {
                val packed = sections[spec.section] ?: continue
                try {
                    total += mergeSection(spec, JSONArray(CloudBackupCodec.unpack(packed)), email)
                } catch (e: Exception) {
                    Log.w(tag, "skip section ${spec.section}: ${e.message}")
                }
            }
        }
        return total
    }

    // ---------- stash (offline logout) ----------

    private fun stashFile(email: String) =
        File(context.filesDir, "backup_stash_" + email.replace("[^a-z0-9_]".toRegex(), "_") + ".json")

    private fun writeStash(email: String, sections: Map<String, String>) {
        val o = JSONObject(); sections.forEach { (k, v) -> o.put(k, v) }
        stashFile(email).writeText(o.toString())
    }

    private fun readStash(email: String): Map<String, String>? {
        val f = stashFile(email)
        if (!f.exists()) return null
        return try {
            val o = JSONObject(f.readText())
            o.keys().asSequence().associateWith { o.getString(it) }
        } catch (e: Exception) { null }
    }

    private fun clearAccountTables() {
        db.runInTransaction {
            val sdb = db.openHelper.writableDatabase
            accountTables.forEach { sdb.execSQL("DELETE FROM $it") }
        }
    }

    // ---------- public API ----------

    /**
     * Call after a successful login. Merges the account's cloud copy (and any offline stash) into the phone.
     * Returns the number of rows brought back.
     */
    suspend fun onLogin(emailRaw: String): Int = withContext(Dispatchers.IO) {
        val email = clean(emailRaw)
        if (email.isBlank()) return@withContext 0
        var restored = 0
        try {
            val owner = meta.getString("owner", "") ?: ""
            if (owner.isNotEmpty() && owner != email) {
                // Another account's leftovers (normally removed at logout). Keep them safe, then clear.
                try { writeStash(owner, exportAll(owner)) } catch (e: Exception) { Log.w(tag, "stash failed: ${e.message}") }
                clearAccountTables()
            }
            meta.edit().putString("owner", email).apply()

            val cloud = kotlinx.coroutines.withTimeoutOrNull(12_000) { firebase.loadBackupSections() }
            if (cloud != null) restored += mergeAll(cloud, email)
            readStash(email)?.let { st ->
                restored += mergeAll(st, email)
                stashFile(email).delete()
            }
            if (cloud != null) meta.edit().putString("restored_for", email).apply()
        } catch (e: Exception) {
            Log.w(tag, "onLogin failed: ${e.message}")
        }
        restored
    }

    /** Upload the account's data. Skipped unless this account's cloud copy was merged first. */
    suspend fun upload(emailRaw: String): Boolean = withContext(Dispatchers.IO) {
        val email = clean(emailRaw)
        if (email.isBlank()) return@withContext false
        if (meta.getString("restored_for", "") != email || meta.getString("owner", "") != email) return@withContext false
        try {
            val all = exportAll(email)
            val changed = all.filter { (k, v) -> meta.getInt("h_$k", 0) != v.hashCode() || meta.getString("hu_$k", "") != email }
            if (changed.isEmpty()) return@withContext true
            val ok = kotlinx.coroutines.withTimeoutOrNull(5_000) { firebase.saveBackupSections(changed) } ?: false
            if (ok) {
                val e = meta.edit()
                changed.forEach { (k, v) -> e.putInt("h_$k", v.hashCode()).putString("hu_$k", email) }
                e.apply()
            }
            ok
        } catch (e: Exception) {
            Log.w(tag, "upload failed: ${e.message}"); false
        }
    }

    /**
     * Call right before logging out (while still signed in). Uploads, then removes the account's data from the
     * phone. If the upload could not happen the data is kept in a private stash for the next login.
     */
    suspend fun onLogout(emailRaw: String) = withContext(Dispatchers.IO) {
        val email = clean(emailRaw)
        if (email.isBlank()) return@withContext
        try {
            val uploaded = upload(email)
            if (!uploaded && meta.getString("owner", "") == email) {
                writeStash(email, exportAll(email))
            }
            if (meta.getString("owner", "") == email) {
                clearAccountTables()
                meta.edit().remove("owner").remove("restored_for").apply()
            }
        } catch (e: Exception) {
            Log.w(tag, "onLogout failed: ${e.message}")
        }
    }

    // ---------- automatic upload after changes ----------

    private var watchJob: Job? = null
    private var watching = false

    /** Uploads 20 seconds after the last change to any personal table. Call once. */
    fun startWatching(scope: CoroutineScope, currentEmail: () -> String) {
        if (watching) return
        watching = true
        val tables = (accountTables + specs.filter { it.userCol != null }.map { it.table }).toTypedArray()
        db.invalidationTracker.addObserver(object : InvalidationTracker.Observer(tables) {
            override fun onInvalidated(tables: Set<String>) {
                watchJob?.cancel()
                watchJob = scope.launch {
                    delay(20_000)
                    val email = currentEmail()
                    if (email.isNotBlank()) upload(email)
                }
            }
        })
    }
}
