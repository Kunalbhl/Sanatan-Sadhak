package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KnowledgeArticleDao {
    @Query("SELECT * FROM knowledge_articles WHERE language = :language ORDER BY id ASC")
    fun getAllArticles(language: String): Flow<List<KnowledgeArticle>>

    @Query("SELECT * FROM knowledge_articles WHERE language = :language AND (title LIKE '%' || :query || '%' OR summary LIKE '%' || :query || '%') ORDER BY id ASC")
    fun searchArticles(query: String, language: String): Flow<List<KnowledgeArticle>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticle(article: KnowledgeArticle)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArticles(articles: List<KnowledgeArticle>)

    @Update
    suspend fun updateArticle(article: KnowledgeArticle)

    @Query("DELETE FROM knowledge_articles WHERE id = :id")
    suspend fun deleteArticleById(id: Int)

    @Query("DELETE FROM knowledge_articles")
    suspend fun clearAllArticles()
}

@Dao
interface CommunityPostDao {
    @Query("SELECT * FROM community_posts ORDER BY isPinned DESC, createdAt DESC")
    fun getAllPosts(): Flow<List<CommunityPost>>

    @Query("SELECT * FROM community_posts WHERE id = :id LIMIT 1")
    suspend fun getPostById(id: Int): CommunityPost?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: CommunityPost)

    @Update
    suspend fun updatePost(post: CommunityPost)

    @Query("DELETE FROM community_posts WHERE id = :id")
    suspend fun deletePostById(id: Int)
}

@Dao
interface PostCommentDao {
    @Query("SELECT * FROM post_comments WHERE postId = :postId ORDER BY createdAt ASC")
    fun getCommentsForPost(postId: Int): Flow<List<PostComment>>

    @Query("SELECT * FROM post_comments ORDER BY createdAt DESC")
    fun getAllComments(): Flow<List<PostComment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: PostComment)

    @Update
    suspend fun updateComment(comment: PostComment)

    @Query("SELECT * FROM post_comments WHERE id = :id LIMIT 1")
    suspend fun getCommentById(id: Int): PostComment?

    @Query("DELETE FROM post_comments WHERE id = :id")
    suspend fun deleteCommentById(id: Int)
}

@Dao
interface BhaktiVideoDao {
    @Query("SELECT * FROM bhakti_videos ORDER BY id DESC")
    fun getAllVideos(): Flow<List<BhaktiVideo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideo(video: BhaktiVideo)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVideos(videos: List<BhaktiVideo>)

    @Update
    suspend fun updateVideo(video: BhaktiVideo)

    @Query("DELETE FROM bhakti_videos WHERE id = :id")
    suspend fun deleteVideoById(id: Int)

    @Query("DELETE FROM bhakti_videos WHERE isCustom = 0")
    suspend fun clearNonCustomVideos()

    @Query("DELETE FROM bhakti_videos WHERE videoId IN (:videoIds)")
    suspend fun deleteByVideoIds(videoIds: List<String>)
}

@Dao
interface KarmaLogDao {
    @Query("SELECT * FROM karma_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<KarmaLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: KarmaLog)
}

@Dao
interface GratitudeLogDao {
    @Query("SELECT * FROM gratitude_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<GratitudeLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: GratitudeLog)
}

@Dao
interface AppSettingDao {
    @Query("SELECT * FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun getSetting(key: String): AppSetting?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSetting(setting: AppSetting)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun getAllMessages(): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages")
    suspend fun clearChat()
}

@Dao
interface FavoriteMantraDao {
    @Query("SELECT * FROM favorite_mantras ORDER BY createdAt DESC")
    fun getAllFavoriteMantras(): Flow<List<FavoriteMantra>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavoriteMantra(mantra: FavoriteMantra)

    @Query("DELETE FROM favorite_mantras WHERE id = :id")
    suspend fun deleteFavoriteMantra(id: Int)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun getUserByEmail(email: String): User?
    
    @Query("SELECT * FROM users WHERE mobileNumber = :mobile LIMIT 1")
    suspend fun getUserByMobile(mobile: String): User?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Query("UPDATE users SET fullName = :fullName, mobileNumber = :mobileNumber, city = :city, state = :state, avatar = :avatar, profileImageUri = :profileImageUri WHERE email = :email")
    suspend fun updateUserProfile(email: String, fullName: String, mobileNumber: String, city: String, state: String, avatar: Int, profileImageUri: String)

    @Query("SELECT * FROM users ORDER BY fullName ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("UPDATE users SET canPost = :canPost WHERE email = :email")
    suspend fun updateUserCanPost(email: String, canPost: Boolean)

    @Query("UPDATE users SET role = :role WHERE email = :email")
    suspend fun updateUserRole(email: String, role: String)
}

@Dao
interface InstagramPostDao {
    @Query("SELECT * FROM instagram_posts ORDER BY createdAt DESC")
    fun getAllInstagramPosts(): Flow<List<InstagramPost>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInstagramPost(post: InstagramPost)

    @Update
    suspend fun updateInstagramPost(post: InstagramPost)

    @Query("DELETE FROM instagram_posts WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ThoughtQuoteDao {
    @Query("SELECT * FROM thought_quotes ORDER BY createdAt DESC")
    fun getAllThoughtQuotes(): Flow<List<ThoughtQuote>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertThoughtQuote(quote: ThoughtQuote)

    @Update
    suspend fun updateThoughtQuote(quote: ThoughtQuote)

    @Query("DELETE FROM thought_quotes WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface AnnouncementDao {
    @Query("SELECT * FROM announcements ORDER BY createdAt DESC")
    fun getAllAnnouncements(): Flow<List<Announcement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnnouncement(announcement: Announcement)

    @Update
    suspend fun updateAnnouncement(announcement: Announcement)

    @Query("DELETE FROM announcements WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface UserFavoriteDao {
    @Query("SELECT * FROM user_favorites WHERE userId = :userId")
    fun getFavorites(userId: String): Flow<List<UserFavorite>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: UserFavorite)

    @Query("DELETE FROM user_favorites WHERE userId = :userId AND targetId = :targetId AND type = :type")
    suspend fun deleteFavorite(userId: String, targetId: String, type: String)
}

@Dao
interface ReadingProgressDao {
    @Query("SELECT * FROM reading_progress WHERE userId = :userId AND articleId = :articleId LIMIT 1")
    suspend fun getProgress(userId: String, articleId: Int): ReadingProgress?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProgress(progress: ReadingProgress)
}

@Dao
interface FestivalDao {
    @Query("SELECT * FROM festivals WHERE date = :date LIMIT 1")
    suspend fun getFestival(date: String): FestivalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFestival(festival: FestivalEntity)

    @Query("SELECT * FROM festivals")
    fun getAllFestivals(): Flow<List<FestivalEntity>>
}

@Database(
    entities = [
        SankalpaLog::class,
        KnowledgeArticle::class,
        BookmarkedArticle::class,
        CommunityPost::class,
        PostComment::class,
        BhaktiVideo::class,
        KarmaLog::class,
        GratitudeLog::class,
        AppSetting::class,
        ChatMessage::class,
        FavoriteMantra::class,
        User::class,
        InstagramPost::class,
        ThoughtQuote::class,
        Announcement::class,
        PanchangEntity::class,
        UserFavorite::class,
        ReadingProgress::class,
        FestivalEntity::class,
        SadhanaProfileEntity::class,
        SadhanaActivityLog::class,
        SadhanaBadgeEntity::class
    ],
    version = 20,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun knowledgeArticleDao(): KnowledgeArticleDao
    abstract fun communityPostDao(): CommunityPostDao
    abstract fun postCommentDao(): PostCommentDao
    abstract fun bhaktiVideoDao(): BhaktiVideoDao
    abstract fun karmaLogDao(): KarmaLogDao
    abstract fun gratitudeLogDao(): GratitudeLogDao
    abstract fun appSettingDao(): AppSettingDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun sankalpaDao(): SankalpaDao
    abstract fun favoriteMantraDao(): FavoriteMantraDao
    abstract fun userDao(): UserDao
    abstract fun instagramPostDao(): InstagramPostDao
    abstract fun thoughtQuoteDao(): ThoughtQuoteDao
    abstract fun announcementDao(): AnnouncementDao
    abstract fun panchangDao(): PanchangDao
    abstract fun userFavoriteDao(): UserFavoriteDao
    abstract fun readingProgressDao(): ReadingProgressDao
    abstract fun festivalDao(): FestivalDao
    abstract fun sadhanaDao(): SadhanaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /** v20: community posts remember where they were written + who wrote them (keeps all data). */
        val MIGRATION_19_20 = object : androidx.room.migration.Migration(19, 20) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                listOf("sourceType", "sourceId", "sourceTitle", "authorEmail", "authorCity").forEach {
                    db.execSQL("ALTER TABLE community_posts ADD COLUMN $it TEXT NOT NULL DEFAULT ''")
                }
            }
        }

        fun getInstance(context: android.content.Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = androidx.room.Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sanatan_sadhak_db"
                )
                // Version 20 is the first public baseline. Every later schema change must add an explicit
                // Migration here (and a schema JSON under app/schemas) so journals and karma logs survive
                // updates. Only the pre-release development versions (1-19) may be rebuilt from scratch.
                .addMigrations(MIGRATION_19_20)
                .fallbackToDestructiveMigrationFrom(true, *(1..18).toList().toIntArray())
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}

@Dao
interface SankalpaDao {
    @Query("SELECT * FROM sankalpa_logs ORDER BY timestamp DESC")
    fun getAllLogs(): kotlinx.coroutines.flow.Flow<List<SankalpaLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: SankalpaLog)
}
