package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

/** Draws a clean devotional card image and opens the share sheet. Nothing is uploaded anywhere. */
object ShareCard {
    private const val W = 1080
    private const val H = 1350

    fun render(headline: String, body: String, footer: String): Bitmap {
        val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG)
        bg.shader = LinearGradient(0f, 0f, 0f, H.toFloat(), intArrayOf(Color.parseColor("#1B0A12"), Color.parseColor("#4A1A10"), Color.parseColor("#B5541A")), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), bg)

        val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        glow.shader = RadialGradient(W / 2f, 470f, 620f, Color.argb(120, 255, 190, 90), Color.TRANSPARENT, Shader.TileMode.CLAMP)
        c.drawCircle(W / 2f, 470f, 620f, glow)

        // quiet lotus line-art
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2.5f; color = Color.argb(70, 255, 224, 138) }
        for (ring in 0..2) {
            val petals = 12 + ring * 6
            val len = 330f + ring * 120f
            for (k in 0 until petals) {
                val a = Math.toRadians(k * 360.0 / petals)
                val x1 = W / 2f + (len * 0.28f * sin(a)).toFloat(); val y1 = 470f - (len * 0.28f * cos(a)).toFloat()
                val x2 = W / 2f + (len * sin(a)).toFloat(); val y2 = 470f - (len * cos(a)).toFloat()
                c.drawLine(x1, y1, x2, y2, line)
            }
            c.drawCircle(W / 2f, 470f, len, line)
        }

        val gold = Color.parseColor("#FFE08A")
        val om = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textSize = 230f; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        c.drawText("ॐ", W / 2f, 400f, om)

        fun drawWrapped(text: String, size: Float, color: Int, top: Float, bold: Boolean, maxLines: Int): Float {
            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; textSize = size; typeface = if (bold) Typeface.create(Typeface.SERIF, Typeface.BOLD) else Typeface.SERIF }
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, tp, W - 200)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(maxLines).setEllipsize(android.text.TextUtils.TruncateAt.END).setLineSpacing(8f, 1f).build()
            c.save(); c.translate(100f, top); layout.draw(c); c.restore()
            return top + layout.height
        }

        val afterHead = drawWrapped(headline, 74f, gold, 560f, true, 3)
        drawWrapped(body, 44f, Color.argb(235, 255, 255, 255), afterHead + 40f, false, 5)

        val foot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(230, 255, 224, 138); textSize = 40f; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
        c.drawText(footer, W / 2f, H - 150f, foot)
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 255, 255, 255); textSize = 32f; textAlign = Paint.Align.CENTER }
        c.drawText("Sanatan Sadhak  ·  sanatan-sadhak.chaloone.com", W / 2f, H - 90f, small)
        return bmp
    }

    fun share(context: Context, headline: String, body: String, footer: String, chooserTitle: String = "Share") {
        try {
            val bmp = render(headline, body, footer)
            val dir = File(context.cacheDir, "share").apply { mkdirs() }
            dir.listFiles()?.forEach { if (System.currentTimeMillis() - it.lastModified() > 3600_000) it.delete() }
            val file = File(dir, "sadhana_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "$headline\n$body\n\nSanatan Sadhak · https://sanatan-sadhak.chaloone.com")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, chooserTitle).apply { if (context !is android.app.Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(chooser)
        } catch (e: Exception) {
            android.util.Log.w("ShareCard", "share failed: ${e.message}")
            android.widget.Toast.makeText(context, "Could not create the share image", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
