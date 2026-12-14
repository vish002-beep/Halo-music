package com.maloy.muzza.ui.halo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.graphics.ColorUtils
import androidx.datastore.preferences.core.edit
import androidx.palette.graphics.Palette
import com.maloy.muzza.constants.AdaptiveSeedKey
import com.maloy.muzza.constants.AdaptiveSeedSourceKey
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Adaptive Atmosphere: derive one usable accent from the wallpaper.
 *
 * Design constraints:
 *  - never on the main thread (decoding + quantisation),
 *  - never twice for the same image (persisted seed keyed by the hero version),
 *  - never produces an unreadable accent (chroma and tone are clamped).
 */
object HaloPaletteExtractor {
    private const val CACHE_SIZE = 6
    private val memory = object : LinkedHashMap<String, Int>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean =
            size > CACHE_SIZE
    }

    fun cached(context: Context, sourceKey: String): Int? {
        synchronized(memory) { memory[sourceKey] }?.let { return it }
        if (context.dataStore.get(AdaptiveSeedSourceKey) != sourceKey) return null
        val stored = context.dataStore.get(AdaptiveSeedKey, 0)
        if (stored == 0) return null
        synchronized(memory) { memory[sourceKey] = stored }
        return stored
    }

    /**
     * Extracts and persists the accent for [file]. Returns null when the image cannot be read
     * (revoked permission, corrupt file) so the caller keeps the manual accent.
     */
    suspend fun extract(context: Context, file: File, sourceKey: String): Int? =
        withContext(Dispatchers.Default) {
            cached(context, sourceKey)?.let { return@withContext it }

            val bitmap = decodeSmall(file) ?: return@withContext null
            val accent = try {
                pickAccent(
                    Palette.from(bitmap)
                        .maximumColorCount(24)
                        .clearFilters()
                        .generate()
                )
            } catch (t: Throwable) {
                null
            } finally {
                bitmap.recycle()
            } ?: return@withContext null

            synchronized(memory) { memory[sourceKey] = accent }
            withContext(Dispatchers.IO) {
                context.dataStore.edit { prefs ->
                    prefs[AdaptiveSeedKey] = accent
                    prefs[AdaptiveSeedSourceKey] = sourceKey
                }
            }
            accent
        }

    private fun pickAccent(palette: Palette): Int? {
        val candidates = listOfNotNull(
            palette.vibrantSwatch,
            palette.lightVibrantSwatch,
            palette.darkVibrantSwatch,
            palette.mutedSwatch,
            palette.lightMutedSwatch,
            palette.darkMutedSwatch,
            palette.dominantSwatch,
        )
        if (candidates.isEmpty()) return null

        // Prefer chroma; reject near-grey swatches because a grey accent makes the whole
        // interface look broken.
        val chosen = candidates.firstOrNull { swatch ->
            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(swatch.rgb, hsl)
            hsl[1] >= 0.16f
        } ?: candidates.first()

        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(chosen.rgb, hsl)
        hsl[1] = hsl[1].coerceIn(0.18f, 0.85f)
        hsl[2] = hsl[2].coerceIn(0.42f, 0.72f)
        return ColorUtils.HSLToColor(hsl)
    }

    private fun decodeSmall(file: File): Bitmap? {
        if (!file.exists() || file.length() == 0L) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0) return null

        var sample = 1
        val target = 96
        while (bounds.outWidth / (sample * 2) >= target && bounds.outHeight / (sample * 2) >= target) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return runCatching { BitmapFactory.decodeFile(file.absolutePath, options) }.getOrNull()
    }

    /** Clamps an accent so text drawn on top of it stays legible. */
    fun readableAccent(color: Int, onDark: Boolean): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = if (onDark) hsl[2].coerceIn(0.55f, 0.78f) else hsl[2].coerceIn(0.30f, 0.48f)
        return ColorUtils.HSLToColor(hsl)
    }
}
