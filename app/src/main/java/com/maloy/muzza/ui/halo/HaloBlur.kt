package com.maloy.muzza.ui.halo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max

/**
 * Pre-blurred wallpapers.
 *
 * A wallpaper used to be blurred with a live render effect on the full-screen photo. That effect
 * has to be re-rendered for the whole surface every time the layer changes - and the scroll blur
 * changes it several times while the feed moves - which is exactly the jerk the feed showed while
 * scrolling. Here the photo is instead decoded small, smoothed once on an IO thread, and kept in
 * a tiny in-memory cache; the result is simply scaled up by the caller, which costs nothing per
 * frame and cannot stutter because a blurred image carries no detail to lose.
 */
object HaloWallpaperBlur {
    /** A handful of radius steps at most; each entry is a small bitmap, not a full-screen one. */
    private const val MAX_CACHED = 8

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHED) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = 1
    }

    /**
     * The wallpaper at [version], blurred to roughly [smallWidth] pixels wide. Runs on IO and
     * returns an already cached bitmap when the same radius was asked for before.
     */
    suspend fun blurred(context: Context, version: Long, smallWidth: Int): ImageBitmap? =
        withContext(Dispatchers.IO) {
            if (version <= 0L || smallWidth <= 0) return@withContext null
            val key = "$version|$smallWidth"
            cache.get(key)?.let { return@withContext it }
            val file = HaloHero.fileFor(context, version) ?: return@withContext null
            val small = decodeSmall(file, smallWidth) ?: return@withContext null
            smooth(small)
            small.asImageBitmap().also { cache.put(key, it) }
        }

    private fun decodeSmall(file: File, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        if (decoded.width <= targetWidth) return decoded

        val height = max(1, (decoded.height.toFloat() * targetWidth / decoded.width).toInt())
        val scaled = Bitmap.createScaledBitmap(decoded, targetWidth, height, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    /**
     * One separable 3x3 box pass. Bilinear upscaling already hides most of the detail; this only
     * removes the blockiness that survives the downscale, so the halo around bright parts of the
     * photo stays round instead of square.
     */
    private fun smooth(bitmap: Bitmap) {
        val width = bitmap.width
        val height = bitmap.height
        if (width < 3 || height < 3) return

        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val horizontal = IntArray(pixels.size)

        for (y in 0 until height) {
            val row = y * width
            for (x in 0 until width) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                for (dx in -1..1) {
                    val c = pixels[row + (x + dx).coerceIn(0, width - 1)]
                    a += c ushr 24
                    r += (c shr 16) and 0xFF
                    g += (c shr 8) and 0xFF
                    b += c and 0xFF
                }
                horizontal[row + x] = ((a / 3) shl 24) or ((r / 3) shl 16) or ((g / 3) shl 8) or (b / 3)
            }
        }

        for (y in 0 until height) {
            for (x in 0 until width) {
                var a = 0
                var r = 0
                var g = 0
                var b = 0
                for (dy in -1..1) {
                    val c = horizontal[(y + dy).coerceIn(0, height - 1) * width + x]
                    a += c ushr 24
                    r += (c shr 16) and 0xFF
                    g += (c shr 8) and 0xFF
                    b += c and 0xFF
                }
                pixels[y * width + x] = ((a / 3) shl 24) or ((r / 3) shl 16) or ((g / 3) shl 8) or (b / 3)
            }
        }

        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
    }
}
