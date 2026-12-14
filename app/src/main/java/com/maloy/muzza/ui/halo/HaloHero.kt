package com.maloy.muzza.ui.halo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max

/**
 * Owns the user's hero wallpaper. The picked image is copied into app-private storage and
 * downscaled once, so rendering never depends on a content Uri that can be revoked and never
 * decodes a full-resolution photo into the heap.
 */
object HaloHero {
    private const val DIR = "halo"
    private const val MAX_EDGE = 1600
    private const val JPEG_QUALITY = 88

    fun directory(context: Context): File =
        File(context.filesDir, DIR).apply { if (!exists()) mkdirs() }

    fun filename(version: Long): String = "hero_$version.jpg"

    fun fileFor(context: Context, version: Long): File? {
        if (version <= 0L) return null
        val file = File(directory(context), filename(version))
        return file.takeIf { it.exists() && it.length() > 0 }
    }

    suspend fun import(context: Context, uri: Uri): Long? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeSampled(context, uri, MAX_EDGE) ?: return@runCatching null
            val version = System.currentTimeMillis()
            val target = File(directory(context), filename(version))
            FileOutputStream(target).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            }
            bitmap.recycle()
            directory(context)
                .listFiles()
                ?.filter { it.name.startsWith("hero_") && it.absolutePath != target.absolutePath }
                ?.forEach { it.delete() }
            version
        }.getOrNull()
    }

    suspend fun deleteAll(context: Context) = withContext(Dispatchers.IO) {
        directory(context).listFiles()?.forEach { it.delete() }
        Unit
    }

    private fun decodeSampled(context: Context, uri: Uri, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxEdge) {
            sample *= 2
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }
}

/**
 * The wallpaper layer every HALO surface shares. Blur is opt-in and modest by default because
 * render-blur is the most expensive effect on a budget device.
 */
@Composable
fun HaloWallpaper(
    modifier: Modifier = Modifier,
    version: Long,
    anchor: Float = 0.5f,
    anchorX: Float = 0.5f,
    zoom: Float = 1f,
    blurRadius: Dp = 0.dp,
    darkness: Float = 0.28f,
    scale: Float = 1.12f,
    bottomScrim: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val context = LocalContext.current
    val file = remember(version) { HaloHero.fileFor(context, version) }
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHaloAccent.current
    // Built once per image: the request used to be rebuilt on every recomposition, which made the
    // wallpaper the most expensive thing to redraw while the feed scrolled.
    val request = remember(context, file) {
        file?.let {
            ImageRequest.Builder(context)
                .data(it)
                .crossfade(false)
                .memoryCacheKey("halo-hero-$version")
                .build()
        }
    }

    // Panning is only ever allowed inside the overflow that the zoom created. The photo used to be
    // translated by up to 45% of the screen while scaled 1.12, which tore a transparent band off
    // one edge and let the screen underneath show through — visible as the home feed peeking below
    // the full-screen player. Scaling with the pan keeps every edge covered.
    val panY = 0.5f - anchor.coerceIn(0f, 1f)
    val panX = 0.5f - anchorX.coerceIn(0f, 1f)
    val panFraction = 0.15f
    val paintScale = (scale * zoom.coerceIn(1f, 2.5f))
        .coerceAtLeast(1f + panFraction * 2f * max(abs(panY), abs(panX)))

    Box(modifier = modifier) {
        // Opaque floor. A blurred image fades out towards its edges; without this the fade would
        // reveal whatever is behind the wallpaper instead of staying inside the player.
        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black)
        )

        val paintModifier = Modifier
            .matchParentSize()
            .graphicsLayer {
                scaleX = paintScale
                scaleY = paintScale
                translationY = panY * (paintScale - 1f) * size.height
                translationX = panX * (paintScale - 1f) * size.width
            }

        if (request != null) {
            // A blurred photo is pre-baked once instead of blurred on every frame. The photo is
            // decoded small, smoothed off the main thread and cached, so neither the feed nor the
            // sheet ever asks the GPU for a full-screen blur while it moves.
            val blurred = if (blurRadius > 0.dp) {
                val density = LocalDensity.current
                val screenWidthDp = LocalConfiguration.current.screenWidthDp
                val radiusPx = with(density) { blurRadius.roundToPx() }.coerceAtLeast(1)
                val smallWidth = (screenWidthDp * density.density /
                        (radiusPx / 3f).coerceAtLeast(1.5f)).toInt().coerceIn(72, 720)
                produceState<ImageBitmap?>(initialValue = null, version, smallWidth) {
                    value = HaloWallpaperBlur.blurred(context, version, smallWidth)
                }.value
            } else {
                null
            }

            if (blurred != null) {
                Image(
                    bitmap = blurred,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.Low,
                    modifier = paintModifier,
                )
            } else {
                // The sharp photo stands in until the pre-blurred copy is ready - never a live
                // render blur, which is what used to stall the frame while scrolling.
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = paintModifier,
                )
            }
        } else {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accent.copy(alpha = 0.30f),
                                scheme.surfaceContainerHigh,
                                scheme.background,
                            )
                        )
                    )
            )
        }

        Box(
            Modifier
                .matchParentSize()
                .background(Color.Black.copy(alpha = darkness.coerceIn(0f, 0.85f)))
        )

        if (bottomScrim) {
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.62f),
                        )
                    )
            )
        }

        content()
    }
}

/**
 * The Home wallpaper.
 *
 * The scroll-driven part of the blur radius is read in here instead of in the feed composable:
 * reading it there invalidated every shelf and every row of the feed each time the quantised blur
 * step changed, which is part of what made the list stutter under the finger.
 */
@Composable
fun HaloFeedWallpaper(
    version: Long,
    anchor: Float,
    anchorX: Float,
    zoom: Float,
    baseBlur: Int,
    softWhileScrolling: Boolean,
    darkness: Float,
) {
    HaloWallpaper(
        modifier = Modifier.fillMaxSize(),
        version = version,
        anchor = anchor,
        anchorX = anchorX,
        zoom = zoom,
        // The soft copy is built once, when Home opens. Reading a scroll position here used to
        // rebuild this whole layer, and its blurred bitmap, the moment the hero left the screen
        // - a guaranteed hitch in the middle of a fling. The wallpaper now stays exactly as it
        // is while the finger moves.
        blurRadius = (baseBlur + if (softWhileScrolling) SCROLL_SOFT_BLUR_DP else 0).dp,
        darkness = darkness,
        scale = 1f,
        bottomScrim = false,
    )
}

/** The extra soften applied when the listener turns on the scrolling wallpaper blur. */
private const val SCROLL_SOFT_BLUR_DP = 12
