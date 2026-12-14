package com.maloy.muzza.ui.wrap

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.FileProvider
import coil.imageLoader
import coil.request.ImageRequest
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Draws the HALO WRAP poster and moves it out of the app.
 *
 * The poster is a real Bitmap drawn with Android Canvas, not a screenshot, so it is sharp at any
 * size and it never contains the app's buttons. It follows the story's design: midnight, one pool
 * of the year's artwork colour, a serif voice for the things you should feel, and only numbers
 * that were actually counted. It is built only when the poster screen is shown.
 */
object HaloWrapPoster {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    private val midnight = Color.parseColor("#100D0D")
    private val espresso = Color.parseColor("#29201D")
    private val ember = Color.parseColor("#D49A7D")
    private val ivory = Color.parseColor("#F2E8D9")
    private val champagne = Color.parseColor("#A98B69")

    private val serif = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
    private val sans = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)

    /** Builds the poster. Album art is optional: a missing or broken URL leaves a quiet panel. */
    suspend fun render(
        context: Context,
        stats: WrapStats,
        name: String,
    ): Bitmap = withContext(Dispatchers.IO) {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // One colour from the year's most-played cover. It is the same tint the story used, and
        // the cache means the poster does not pay for a second Palette pass.
        val tint = WrapTints.tintFor(context, stats.topSong?.artworkUrl)

        drawBackdrop(canvas, tint)

        val margin = 88f
        val contentWidth = WIDTH - margin * 2

        // Header: the edition on the left, the year on the right, one hairline between.
        canvas.drawText(
            "HALO WRAP",
            margin,
            118f,
            textPaint(26f, champagne, sans).apply { letterSpacing = 0.32f },
        )
        canvas.drawText(
            stats.edition.toString(),
            WIDTH - margin,
            118f,
            textPaint(28f, champagne, serif).apply { textAlign = Paint.Align.RIGHT },
        )
        drawHairline(canvas, 154f, margin)

        // The cover, sharp and quiet. No frame, no badge.
        val artSize = 470f
        val artLeft = (WIDTH - artSize) / 2f
        val artTop = 200f
        val artRect = RectF(artLeft, artTop, artLeft + artSize, artTop + artSize)
        val art = loadArtwork(context, stats.topSong?.artworkUrl ?: stats.topArtistImageUrl)

        if (art != null) {
            canvas.save()
            canvas.clipRoundRect(artRect, 8f, 8f)
            canvas.drawBitmap(art, null, artRect, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
            art.recycle()
        } else {
            canvas.drawRoundRect(
                artRect,
                8f,
                8f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E1917") },
            )
            canvas.drawText(
                "HALO",
                artRect.centerX(),
                artRect.centerY() + 14f,
                textPaint(34f, champagne, sans).apply {
                    letterSpacing = 0.3f
                    textAlign = Paint.Align.CENTER
                },
            )
        }

        var y = artTop + artSize + 88f

        stats.topSong?.let { song ->
            y = drawFitted(canvas, song.title, margin, y, 52f, ivory, serif, contentWidth, 2) + 44f
            song.artist?.let { artist ->
                y = drawFitted(canvas, artist, margin, y, 29f, champagne, sans, contentWidth, 1) + 26f
            }
        }

        y += 34f
        canvas.drawText(
            "LISTENING",
            margin,
            y,
            textPaint(23f, champagne, sans).apply { letterSpacing = 0.28f },
        )
        y += 96f

        // One hero figure, the same one the journey page leads with.
        val hours = stats.totalPlayTimeMs / 3_600_000
        val minutes = ((stats.totalPlayTimeMs % 3_600_000) / 60_000).toInt()
        val showHours = hours > 0
        val heroNumber = format(if (showHours) hours else minutes.toLong())
        val heroUnit = when {
            showHours && hours == 1L -> "hour"
            showHours -> "hours"
            minutes == 1 -> "minute"
            else -> "minutes"
        }
        val numberPaint = textPaint(96f, ivory, serif)
        canvas.drawText(heroNumber, margin, y, numberPaint)
        canvas.drawText(
            heroUnit,
            margin + numberPaint.measureText(heroNumber) + 14f,
            y,
            textPaint(31f, champagne, serif),
        )

        if (showHours && minutes > 0) {
            y += 40f
            canvas.drawText(
                "and ${format(minutes.toLong())} minutes",
                margin,
                y,
                textPaint(25f, alpha(ivory, 0.60f), sans),
            )
        }

        y += 46f
        drawHairline(canvas, y, margin)
        y += 60f

        y = drawRow(canvas, "Songs played", format(stats.totalPlays.toLong()), margin, y, contentWidth)
        y = drawRow(canvas, "Different songs", format(stats.distinctSongs.toLong()), margin, y, contentWidth)
        y = drawRow(canvas, "Artists heard", format(stats.distinctArtists.toLong()), margin, y, contentWidth)
        stats.listeningAge?.let { age ->
            y = drawRow(canvas, "Listening age", age.toString(), margin, y, contentWidth)
        }

        drawHairline(canvas, y - 18f, margin)
        y += 26f

        stats.topArtistName?.let { artist ->
            canvas.drawText(
                "ARTIST OF THE YEAR",
                margin,
                y,
                textPaint(23f, champagne, sans).apply { letterSpacing = 0.28f },
            )
            y += 46f
            y = drawFitted(canvas, artist, margin, y, 34f, ivory, serif, contentWidth, 1) + 40f
        }

        // The rhythm line stands in for a genre, which HALO does not measure.
        val loudest = stats.months.maxByOrNull { it.playTimeMs }
        if (loudest != null && loudest.playTimeMs > 0) {
            y = drawFitted(
                canvas,
                "${wrapMonthName(loudest.month)} was your loudest month.",
                margin,
                y,
                28f,
                alpha(ivory, 0.72f),
                serif,
                contentWidth,
                2,
            ) + 40f
        }

        stats.personality?.let { personality ->
            canvas.drawText(
                "YOU ARE",
                margin,
                y,
                textPaint(23f, champagne, sans).apply { letterSpacing = 0.28f },
            )
            y += 46f
            drawFitted(canvas, personality.title, margin, y, 36f, ember, serif, contentWidth, 1)
        }

        drawFooter(canvas, stats, name, margin)

        bitmap
    }

    /** Midnight, a warm floor, and one quiet pool of the year's artwork colour. */
    private fun drawBackdrop(canvas: Canvas, tint: androidx.compose.ui.graphics.Color?) {
        canvas.drawRect(
            0f,
            0f,
            WIDTH.toFloat(),
            HEIGHT.toFloat(),
            Paint().apply {
                shader = LinearGradient(
                    0f,
                    0f,
                    0f,
                    HEIGHT.toFloat(),
                    intArrayOf(midnight, espresso, Color.parseColor("#0C0909")),
                    floatArrayOf(0f, 0.58f, 1f),
                    Shader.TileMode.CLAMP,
                )
            },
        )

        if (tint == null) return
        canvas.drawRect(
            0f,
            0f,
            WIDTH.toFloat(),
            HEIGHT.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    WIDTH * 0.18f,
                    HEIGHT * 0.06f,
                    WIDTH * 1.20f,
                    intArrayOf(alpha(tint.toArgb(), 0.22f), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            },
        )
        canvas.drawRect(
            0f,
            0f,
            WIDTH.toFloat(),
            HEIGHT.toFloat(),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    WIDTH * 0.95f,
                    HEIGHT * 0.78f,
                    WIDTH * 0.95f,
                    intArrayOf(alpha(tint.toArgb(), 0.12f), Color.TRANSPARENT),
                    null,
                    Shader.TileMode.CLAMP,
                )
            },
        )
    }

    private fun drawFooter(canvas: Canvas, stats: WrapStats, name: String, margin: Float) {
        drawHairline(canvas, HEIGHT - 226f, margin)

        canvas.drawText(
            if (name.isBlank()) "A year in music" else name,
            margin,
            HEIGHT - 158f,
            textPaint(34f, ivory, serif),
        )
        canvas.drawText(
            "Your ${stats.edition} with HALO",
            margin,
            HEIGHT - 112f,
            textPaint(24f, champagne, sans),
        )
        canvas.drawText(
            "MADE BY VISHRANTH",
            WIDTH - margin,
            HEIGHT - 112f,
            textPaint(20f, alpha(champagne, 0.70f), sans).apply {
                letterSpacing = 0.18f
                textAlign = Paint.Align.RIGHT
            },
        )
    }

    private fun drawHairline(canvas: Canvas, y: Float, margin: Float) {
        canvas.drawRect(
            margin,
            y,
            WIDTH - margin,
            y + 1f,
            Paint().apply { color = alpha(ivory, 0.13f) },
        )
    }

    /** One label on the left, one figure on the right. Returns the next baseline. */
    private fun drawRow(
        canvas: Canvas,
        label: String,
        value: String,
        margin: Float,
        y: Float,
        contentWidth: Float,
    ): Float {
        canvas.drawText(
            label.uppercase(Locale.getDefault()),
            margin,
            y,
            textPaint(22f, alpha(champagne, 0.85f), sans).apply { letterSpacing = 0.18f },
        )
        canvas.drawText(
            value,
            WIDTH - margin,
            y,
            textPaint(30f, ivory, serif).apply { textAlign = Paint.Align.RIGHT },
        )
        return y + 58f
    }

    /**
     * Saves the poster to Pictures/HALO WRAP. On Android 10 and later no storage permission is
     * needed. On older versions the caller must hold WRITE_EXTERNAL_STORAGE.
     */
    suspend fun saveToGallery(
        context: Context,
        bitmap: Bitmap,
        edition: Int,
    ): Uri? = withContext(Dispatchers.IO) {
        val fileName = "HALO_WRAP_$edition.png"
        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/HALO WRAP")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            val written = runCatching {
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                } ?: false
            }.getOrDefault(false)

            if (!written) {
                runCatching { resolver.delete(uri, null, null) }
                return@withContext null
            }

            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            return@withContext uri
        }

        // Android 9 and older: write a real file, then tell the gallery about it.
        @Suppress("DEPRECATION")
        val dir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
            "HALO WRAP"
        )
        if (!dir.exists() && !dir.mkdirs()) return@withContext null
        val file = File(dir, fileName)
        runCatching {
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
        }.onFailure { return@withContext null }

        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            @Suppress("DEPRECATION")
            put(MediaStore.Images.Media.DATA, file.absolutePath)
        }
        runCatching {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull()
    }

    /**
     * Writes a copy into the app cache and shares that copy. A cache file with the app's own
     * FileProvider opens in every app, while a MediaStore row can be refused by some of them.
     */
    suspend fun share(
        context: Context,
        bitmap: Bitmap,
        edition: Int,
    ): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "wrap").apply { mkdirs() }
            val file = File(dir, "halo_wrap_$edition.png")
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.FileProvider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "My ${edition} with HALO.")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share your year"))
            true
        }.getOrDefault(false)
    }

    /** The poster needs the cover at one fixed size, not at its full resolution. */
    private suspend fun loadArtwork(context: Context, url: String?): Bitmap? {
        if (url.isNullOrBlank()) return null
        return runCatching {
            val request = ImageRequest.Builder(context)
                .data(url)
                .size(640, 640)
                .allowHardware(false)
                .build()
            val drawable = context.imageLoader.execute(request).drawable
                ?: return@runCatching null
            val width = drawable.intrinsicWidth.coerceAtLeast(1)
            val height = drawable.intrinsicHeight.coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, canvas.width, canvas.height)
            drawable.draw(canvas)
            bitmap
        }.getOrNull()
    }

    private fun textPaint(size: Float, color: Int, typeface: Typeface) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            this.typeface = typeface
        }

    private fun alpha(color: Int, value: Float): Int =
        (color and 0x00FFFFFF) or (((value * 255).toInt().coerceIn(0, 255)) shl 24)

    /**
     * Draws [text] at [size], shrinking it a little when a long name would leave the page, and
     * returns the next baseline. It never cuts a word in half on the first line.
     */
    private fun drawFitted(
        canvas: Canvas,
        text: String,
        x: Float,
        firstBaseline: Float,
        size: Float,
        color: Int,
        typeface: Typeface,
        maxWidth: Float,
        maxLines: Int,
    ): Float {
        var paint = textPaint(size, color, typeface)
        var remaining = size
        while (remaining > size * 0.7f && paint.measureText(text) > maxWidth * maxLines) {
            remaining -= 2f
            paint = textPaint(remaining, color, typeface)
        }
        return drawWrapped(canvas, text, x, firstBaseline, paint, maxWidth, maxLines)
    }

    /** Draws up to [maxLines] lines and returns the y of the last baseline. */
    private fun drawWrapped(
        canvas: Canvas,
        text: String,
        x: Float,
        startY: Float,
        paint: Paint,
        maxWidth: Float,
        maxLines: Int,
    ): Float {
        val words = text.split(' ').filter { it.isNotEmpty() }
        val lineHeight = paint.textSize * 1.16f
        val lines = mutableListOf<String>()
        var index = 0

        while (index < words.size && lines.size < maxLines) {
            var line = ""
            while (index < words.size) {
                val candidate = if (line.isEmpty()) words[index] else "$line ${words[index]}"
                if (paint.measureText(candidate) <= maxWidth) {
                    line = candidate
                    index++
                } else {
                    break
                }
            }
            // A single word wider than the page still needs a line of its own.
            if (line.isEmpty() && index < words.size) {
                line = words[index]
                index++
            }
            if (line.isNotEmpty()) lines.add(line)
        }

        // More words than lines: mark the cut on the last line instead of dropping the rest.
        if (index < words.size && lines.isNotEmpty()) {
            var last = lines.last()
            while (last.isNotEmpty() && paint.measureText("$last…") > maxWidth) {
                last = last.dropLast(1)
            }
            lines[lines.lastIndex] = "$last…"
        }

        var y = startY
        lines.forEach { line ->
            canvas.drawText(line, x, y, paint)
            y += lineHeight
        }
        return y - lineHeight
    }

    private fun format(value: Long) = String.format(Locale.getDefault(), "%,d", value)

    private fun Canvas.clipRoundRect(rect: RectF, rx: Float, ry: Float) {
        val path = Path().apply { addRoundRect(rect, rx, ry, Path.Direction.CW) }
        clipPath(path)
    }

    /** Reads a PNG that the app itself wrote (used only by tests and tools). */
    fun read(file: File): Bitmap? = BitmapFactory.decodeFile(file.absolutePath)
}
