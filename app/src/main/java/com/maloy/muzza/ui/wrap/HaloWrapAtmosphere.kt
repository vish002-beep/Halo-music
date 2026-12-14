package com.maloy.muzza.ui.wrap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Turns one cover into one quiet colour.
 *
 * The colour is never allowed to be loud: saturation and lightness are clamped, so blue artwork
 * gives a faint blue and red artwork gives a faint crimson, while the ivory text stays readable.
 * The result is cached per URL and computed off the main thread, once.
 */
object WrapTints {

    private val memory = object : LruCache<String, Int>(8) {
        override fun sizeOf(key: String, value: Int): Int = 1
    }

    suspend fun tintFor(context: Context, url: String?): Color? {
        if (url.isNullOrBlank()) return null
        memory.get(url)?.let { return Color(it) }

        return withContext(Dispatchers.IO) {
            val rgb = runCatching {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .size(96, 96)
                    .allowHardware(false)
                    .build()
                val drawable = context.imageLoader.execute(request).drawable
                    ?: return@runCatching null
                val width = drawable.intrinsicWidth.coerceIn(1, 128)
                val height = drawable.intrinsicHeight.coerceIn(1, 128)
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)

                val palette = Palette.from(bitmap).maximumColorCount(16).generate()
                bitmap.recycle()

                val swatches = listOfNotNull(
                    palette.mutedSwatch,
                    palette.darkMutedSwatch,
                    palette.vibrantSwatch,
                    palette.darkVibrantSwatch,
                    palette.dominantSwatch,
                )
                swatches.firstOrNull { swatch ->
                    val hsl = FloatArray(3)
                    ColorUtils.colorToHSL(swatch.rgb, hsl)
                    hsl[1] >= 0.12f
                }?.rgb ?: swatches.firstOrNull()?.rgb
            }.getOrNull() ?: return@withContext null

            val hsl = FloatArray(3)
            ColorUtils.colorToHSL(rgb, hsl)
            hsl[1] = hsl[1].coerceIn(0.20f, 0.55f)
            hsl[2] = hsl[2].coerceIn(0.34f, 0.54f)
            val clamped = ColorUtils.HSLToColor(hsl)

            memory.put(url, clamped)
            Color(clamped)
        }
    }
}

/**
 * The page wash of HALO WRAP.
 *
 * The flower film plays full screen behind the story, under a dark scrim and a soft bloom, so
 * every card reads on the same quiet ground. A faint colour from the year's top cover is added on
 * top of the scrim; it never competes with the text.
 *
 * When the listener has a photo or a video of their own, that layer would sit between the film
 * and the scrim - there is no picker in this build, so the film is the whole backdrop.
 */
@Composable
internal fun WrapBackdrop(
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    val tint = LocalWrapTint.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WrapMidnight),
    ) {
        WrapFlowerLayer(
            reduceMotion = reduceMotion,
            modifier = Modifier.matchParentSize(),
        )
        WrapFlowerScrim(
            tint = tint,
            modifier = Modifier.matchParentSize(),
        )
        content()
    }
}
