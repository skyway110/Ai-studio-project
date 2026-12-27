package com.example.share

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.model.HafezPoem
import java.io.File
import java.io.FileOutputStream

enum class CardTemplate(val key: String, val labelFa: String) {
    MIDNIGHT_GOLD("midnight_gold", "لاجورد و طلایی"),
    IVORY_TAZHIB("ivory_tazhib", "تذهیب عاجی"),
    ROSE_NIGHTINGALE("rose_nightingale", "گل و بلبل")
}

enum class CardAspectRatio(
    val key: String,
    val labelFa: String,
    val widthPx: Int,
    val heightPx: Int
) {
    STORY_9_16("story", "استوری ۹:۱۶", 1080, 1920),
    POST_1_1("square", "پست ۱:۱", 1080, 1080),
    PORTRAIT_4_5("portrait", "اشتراک ۴:۵", 1080, 1350)
}

object FortuneCardGenerator {

    fun renderCardBitmap(
        context: Context,
        poem: HafezPoem,
        shortInterpretation: String,
        template: CardTemplate,
        ratio: CardAspectRatio
    ): Bitmap {
        val w = ratio.widthPx
        val h = ratio.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val amiriTypeface = ResourcesCompat.getFont(context, R.font.amiri) ?: Typeface.SERIF
        val vazirTypeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.SANS_SERIF

        val textColor: Int
        val accentColor: Int
        val mutedColor: Int

        when (template) {
            CardTemplate.MIDNIGHT_GOLD -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        intArrayOf(
                            Color.parseColor("#071426"),
                            Color.parseColor("#0D253E"),
                            Color.parseColor("#0A1D2C")
                        ),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
                drawCornerGlow(canvas, w, h, Color.parseColor("#C9A24B"))
                textColor = Color.parseColor("#F8F1E2")
                accentColor = Color.parseColor("#E9CB7B")
                mutedColor = Color.parseColor("#C8C0AE")
            }

            CardTemplate.IVORY_TAZHIB -> {
                val raw = BitmapFactory.decodeResource(context.resources, R.drawable.img_manuscript_page)
                drawCenterCrop(canvas, raw, w, h)
                raw.recycle()
                val overlay = Paint().apply { color = Color.argb(40, 248, 241, 226) }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), overlay)
                textColor = Color.parseColor("#142133")
                accentColor = Color.parseColor("#8C6A22")
                mutedColor = Color.parseColor("#3D4E63")
            }

            CardTemplate.ROSE_NIGHTINGALE -> {
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, h.toFloat(),
                        intArrayOf(
                            Color.parseColor("#061325"),
                            Color.parseColor("#0F2D3A"),
                            Color.parseColor("#071426")
                        ),
                        null, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)
                val art = BitmapFactory.decodeResource(context.resources, R.drawable.img_rose_nightingale)
                val artHeight = (h * 0.34f).toInt()
                val artRect = RectF(76f, 92f, w - 76f, 92f + artHeight)
                val srcRect = Rect(0, 0, art.width, art.height)
                canvas.drawBitmap(art, srcRect, artRect, Paint(Paint.ANTI_ALIAS_FLAG))
                art.recycle()
                val frame = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = 4f
                    color = Color.parseColor("#C9A24B")
                }
                canvas.drawRect(artRect, frame)
                textColor = Color.parseColor("#F8F1E2")
                accentColor = Color.parseColor("#E9CB7B")
                mutedColor = Color.parseColor("#D4CCC0")
            }
        }

        // Ornamental double golden border
        val outerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 5f
            color = accentColor
        }
        val innerBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(150, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        }
        canvas.drawRoundRect(RectF(36f, 36f, w - 36f, h - 36f), 28f, 28f, outerBorder)
        canvas.drawRoundRect(RectF(52f, 52f, w - 52f, h - 52f), 22f, 22f, innerBorder)

        // Small turquoise shamseh emblem top
        val topHeaderY = if (template == CardTemplate.ROSE_NIGHTINGALE) {
            (h * 0.34f) + 148f
        } else {
            h * 0.14f
        }
        drawShamsehDot(canvas, w / 2f, topHeaderY - 40f, accentColor)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = vazirTypeface
            textSize = 34f
            color = accentColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("فال حافظ شیرازی • غزل ${poem.ghazalNumber}", w / 2f, topHeaderY + 18f, titlePaint)

        // Selected first two couplets for crisp card readability
        val verseText = poem.verses.take(2).joinToString("\n\n") {
            "${it.firstHemistich}\n${it.secondHemistich}"
        }
        val versePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = amiriTypeface
            textSize = when (ratio) {
                CardAspectRatio.STORY_9_16 -> 54f
                CardAspectRatio.PORTRAIT_4_5 -> 48f
                CardAspectRatio.POST_1_1 -> 44f
            }
            color = textColor
        }
        val contentWidth = w - 180
        val verseLayout = StaticLayout.Builder.obtain(
            verseText, 0, verseText.length, versePaint, contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(14f, 1.15f)
            .build()

        val verseY = topHeaderY + 78f
        canvas.save()
        canvas.translate(90f, verseY)
        verseLayout.draw(canvas)
        canvas.restore()

        // Ornamental divider
        val divY = verseY + verseLayout.height + 48f
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.5f
            color = accentColor
        }
        canvas.drawLine(w * 0.25f, divY, w * 0.75f, divY, divPaint)

        // Short interpretation
        val interpText = shortInterpretation.take(210)
        val interpPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = vazirTypeface
            textSize = when (ratio) {
                CardAspectRatio.STORY_9_16 -> 34f
                else -> 29f
            }
            color = mutedColor
        }
        val interpLayout = StaticLayout.Builder.obtain(
            interpText, 0, interpText.length, interpPaint, contentWidth
        )
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(10f, 1.2f)
            .build()

        canvas.save()
        canvas.translate(90f, divY + 42f)
        interpLayout.draw(canvas)
        canvas.restore()

        // Footer branding
        val brandPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = vazirTypeface
            textSize = 26f
            color = accentColor
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("« لسان‌الغیب • دیوان حافظ »", w / 2f, h - 84f, brandPaint)

        return bitmap
    }

    private fun drawCenterCrop(canvas: Canvas, src: Bitmap, destW: Int, destH: Int) {
        val scale = maxOf(destW.toFloat() / src.width, destH.toFloat() / src.height)
        val scaledW = src.width * scale
        val scaledH = src.height * scale
        val left = (destW - scaledW) / 2f
        val top = (destH - scaledH) / 2f
        canvas.drawBitmap(src, null, RectF(left, top, left + scaledW, top + scaledH), Paint(Paint.ANTI_ALIAS_FLAG))
    }

    private fun drawCornerGlow(canvas: Canvas, w: Int, h: Int, gold: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, Color.red(gold), Color.green(gold), Color.blue(gold))
        }
        canvas.drawCircle(w / 2f, h * 0.25f, w * 0.55f, p)
    }

    private fun drawShamsehDot(canvas: Canvas, cx: Float, cy: Float, gold: Int) {
        val pGold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold }
        val pTurq = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#16A0A6") }
        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(45f)
        canvas.drawRect(-14f, -14f, 14f, 14f, pGold)
        canvas.rotate(-45f)
        canvas.drawCircle(0f, 0f, 8f, pTurq)
        canvas.restore()
    }

    fun cacheBitmapForSharing(context: Context, bitmap: Bitmap, fileName: String): Uri {
        val dir = File(context.cacheDir, "fortune_cards").apply { mkdirs() }
        val file = File(dir, "$fileName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    fun savePngToGallery(context: Context, bitmap: Bitmap, displayName: String): Result<String> {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/FalHafez")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return Result.failure(IllegalStateException("عدم امکان ایجاد فایل تصویر"))

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            Result.success("تصویر در گالری (پوشه FalHafez) ذخیره شد.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun shareImage(context: Context, uri: Uri, caption: String, targetPackage: String? = null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (targetPackage != null) setPackage(targetPackage)
        }
        try {
            if (targetPackage != null) {
                context.startActivity(intent)
            } else {
                context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری کارت فال حافظ"))
            }
        } catch (_: Exception) {
            // Fall back to universal share chooser if WhatsApp/Telegram not installed
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, caption)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(fallback, "اشتراک‌گذاری کارت فال حافظ"))
        }
    }

    fun sharePlainText(context: Context, title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "اشتراک‌گذاری فال حافظ"))
    }
}
