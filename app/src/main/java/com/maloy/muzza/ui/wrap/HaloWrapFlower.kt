package com.maloy.muzza.ui.wrap

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.PowerManager
import android.view.TextureView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.ExoPlayer

/*
 * The flower film behind HALO WRAP.
 *
 * The film is a looped, silent 8.8 s clip that ships inside the app, so the wrap owns its own
 * background and no network is needed. It plays in one ExoPlayer that is created when the layer
 * enters composition and released when it leaves, and it pauses whenever the screen is not in the
 * foreground. A TextureView sized to the film's own shape draws it, so the picture is cropped to
 * fill the screen and never stretched, and nothing is decoded per Compose frame.
 *
 * Reduced motion and battery saver hold one still frame instead of running the film.
 */

/** The film inside the APK. Media3 resolves `asset:///` through its own asset data source. */
private const val FLOWER_ASSET = "asset:///flower_bloom.mp4"

/** The picture held when motion is off: a frame where the bloom is open. */
private const val FLOWER_STILL_MS = 1_800L

/** Used until the decoder reports the real video size. */
private const val FALLBACK_ASPECT = 16f / 9f

/**
 * The film, cropped to cover [modifier]'s box.
 *
 * The player is released in [DisposableEffect] when the layer leaves composition, which is what
 * frees the video decoder and the decoder buffers.
 */
@Composable
internal fun WrapFlowerLayer(
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val still = reduceMotion || rememberWrapPowerSave()
    var aspect by remember { mutableFloatStateOf(FALLBACK_ASPECT) }

    val player = remember(context) {
        ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(FLOWER_ASSET))
            repeatMode = Player.REPEAT_MODE_ALL
            // The film is decoration: it is always silent.
            volume = 0f
            prepare()
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    aspect = videoSize.width.toFloat() / videoSize.height.toFloat()
                }
            }
        }
        player.addListener(listener)
        onDispose {
            runCatching { player.removeListener(listener) }
            runCatching { player.setVideoTextureView(null) }
            runCatching { player.release() }
        }
    }

    // A still frame parks the decoder and holds one picture, so no frames are drawn per second.
    DisposableEffect(player, still) {
        if (still) {
            runCatching {
                player.pause()
                player.seekTo(FLOWER_STILL_MS)
            }
        } else {
            runCatching { player.play() }
        }
        onDispose { }
    }

    // Backgrounding stops the film. The wrap is never allowed to decode behind another app.
    DisposableEffect(player, lifecycleOwner, still) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    if (!still) runCatching { player.play() }
                }

                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    runCatching { player.pause() }
                }

                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { player.pause() }
        }
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BoxWithConstraints(
        modifier = modifier.clipToBounds(),
        contentAlignment = Alignment.Center,
    ) {
        // Cover, not fit: the view takes the film's aspect and is larger than the box on one
        // axis. The extra part is clipped, so the picture always fills the screen unstretched.
        val videoAspect = aspect.coerceIn(0.3f, 3.4f)
        val boxWidth = maxWidth.value
        val boxHeight = maxHeight.value
        val boxAspect = if (boxHeight > 0f) boxWidth / boxHeight else 1f
        val frameWidth: Dp
        val frameHeight: Dp
        if (videoAspect >= boxAspect) {
            frameHeight = maxHeight
            frameWidth = maxHeight * videoAspect
        } else {
            frameWidth = maxWidth
            frameHeight = maxWidth / videoAspect
        }

        AndroidView(
            modifier = Modifier.size(frameWidth, frameHeight),
            factory = { viewContext ->
                TextureView(viewContext).also { view -> player.setVideoTextureView(view) }
            },
        )
    }
}

/**
 * The dark veil over the film: a gradient scrim at the top and the bottom so ivory text stays
 * readable, plus two soft light pools that read as bloom. All of it is a gradient drawn once per
 * frame, so the scrim never allocates an image.
 */
@Composable
internal fun WrapFlowerScrim(
    modifier: Modifier = Modifier,
    tint: Color? = null,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val unit = size.minDimension

        // Soft light bloom, the way the petals catch the light in the film.
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0x2EFFD9A8), Color.Transparent),
                center = Offset(w * 0.30f, h * 0.22f),
                radius = unit * 0.85f,
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(Color(0x24FFC48A), Color.Transparent),
                center = Offset(w * 0.78f, h * 0.62f),
                radius = unit * 0.70f,
            )
        )

        // The colour of the year's top cover, kept very quiet under the film.
        if (tint != null) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(tint.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(w * 0.18f, h * 0.90f),
                    radius = unit * 0.80f,
                )
            )
        }

        // The scrim: heavy at the bottom for the cards and the footer, lighter across the middle.
        drawRect(
            Brush.verticalGradient(
                0f to WrapMidnight.copy(alpha = 0.62f),
                0.34f to WrapMidnight.copy(alpha = 0.30f),
                0.68f to WrapMidnight.copy(alpha = 0.55f),
                1f to WrapMidnight.copy(alpha = 0.94f),
            )
        )
    }
}

/** True while the phone is in battery saver. Read once, then kept current by a receiver. */
@Composable
private fun rememberWrapPowerSave(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var saving by remember { mutableStateOf(readPowerSave(context)) }

    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context?, intent: Intent?) {
                saving = readPowerSave(context)
            }
        }
        val filter = IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        val registered = runCatching {
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }.isSuccess

        // The mode can also change while the app is paused, so the value is read again on resume.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) saving = readPowerSave(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (registered) runCatching { context.unregisterReceiver(receiver) }
        }
    }

    return saving
}

private fun readPowerSave(context: Context): Boolean =
    runCatching {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode
    }.getOrNull() == true
