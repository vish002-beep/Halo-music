package com.maloy.muzza.ui.halo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.Visualizer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The player's background in Maniac mode: three slow blooms of the current artwork's dominant
 * colours, drifting and orbiting behind everything. It is one Canvas that repaints in the draw
 * phase only — no layout, no blur, so it stays cheap even on a mid-range phone.
 */
@Composable
fun ManiacAurora(
    colors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val accent = LocalHaloAccent.current
    val palette = remember(colors, accent) {
        val base = colors.filter { it.alpha > 0.01f }.take(3)
        when {
            base.size >= 2 -> base
            base.size == 1 -> listOf(base[0], accent)
            else -> listOf(accent, accent.copy(alpha = 0.55f))
        }
    }
    // The aurora is a slow loop that nobody sees while the app is behind another window, so it
    // is not composed at all then: its two animation clocks stop with the page.
    if (!rememberHaloForeground()) return
    val transition = rememberInfiniteTransition(label = "maniac_aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "maniac_aurora_drift",
    )
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 42000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "maniac_aurora_spin",
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = drift
        val radius = size.minDimension * 1.05f
        rotate(degrees = spin, pivot = Offset(w / 2f, h * 0.42f)) {
            drawBloom(
                color = palette.getOrElse(0) { palette.first() },
                alpha = 0.34f,
                center = Offset(w * (0.16f + 0.10f * p), h * (0.16f + 0.06f * p)),
                radius = radius,
            )
            drawBloom(
                color = palette.getOrElse(1) { palette.first() },
                alpha = 0.26f,
                center = Offset(w * (0.92f - 0.14f * p), h * (0.34f + 0.10f * p)),
                radius = radius * 0.86f,
            )
            if (palette.size > 2) {
                drawBloom(
                    color = palette[2],
                    alpha = 0.20f,
                    center = Offset(w * (0.42f + 0.22f * p), h * (0.86f - 0.10f * p)),
                    radius = radius * 0.78f,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBloom(
    color: Color,
    alpha: Float,
    center: Offset,
    radius: Float,
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), color.copy(alpha = alpha * 0.35f), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/**
 * Halo rings behind/over the artwork that swell with the live waveform. The amplitude is pulled
 * through a lambda so a new level only repaints this Canvas instead of recomposing the player.
 */
@Composable
fun ManiacHaloRing(
    amplitude: () -> Float,
    modifier: Modifier = Modifier,
) {
    val accent = LocalHaloAccent.current
    Canvas(modifier = modifier) {
        val level = amplitude().coerceIn(0f, 1f)
        if (level <= 0.03f) return@Canvas
        repeat(3) { index ->
            val swell = 0.015f + level * (0.055f + index * 0.028f)
            drawCircle(
                color = accent.copy(alpha = (0.22f - index * 0.06f) * level),
                radius = size.minDimension * (0.5f + swell + index * 0.018f),
                center = center,
                style = Stroke(width = 2f + level * 7f),
            )
        }
    }
}

/**
 * Live output level for the halo.
 *
 * A [Visualizer] on the player's own audio session is the real thing, but Android only hands the
 * waveform out with RECORD_AUDIO granted. When the permission is missing, the session is unknown,
 * or the effect refuses to start on this output, it degrades to a soft simulated pulse while music
 * plays rather than throwing or showing a dead ring.
 */
@Composable
fun rememberHaloAmplitude(
    audioSessionId: Int,
    isPlaying: Boolean,
    enabled: Boolean,
): () -> Float {
    val context = LocalContext.current
    val level = remember { mutableFloatStateOf(0f) }
    val canVisualize = remember(audioSessionId, enabled) {
        enabled && audioSessionId > 0 && hasRecordAudio(context)
    }

    DisposableEffect(canVisualize, audioSessionId) {
        if (!canVisualize) {
            level.floatValue = 0f
            return@DisposableEffect onDispose { }
        }
        var visualizer: Visualizer? = null
        try {
            val created = Visualizer(audioSessionId)
            val captureSize = Visualizer.getCaptureSizeRange()
                .getOrNull(0)
                ?.coerceAtMost(1024)
                ?: 1024
            created.captureSize = captureSize
            created.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int,
                    ) {
                        if (waveform == null || waveform.isEmpty()) return
                        var sum = 0.0
                        for (sample in waveform) {
                            val value = (sample.toInt() and 0xFF) - 128
                            sum += (value * value).toDouble()
                        }
                        val rms = (sqrt(sum / waveform.size) / 110.0).toFloat().coerceIn(0f, 1f)
                        // Low-pass so the ring breathes with the track instead of flickering.
                        level.floatValue = level.floatValue * 0.70f + rms * 0.30f
                    }

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int,
                    ) = Unit
                },
                Visualizer.getMaxCaptureRate() / 2,
                true,
                false,
            )
            created.enabled = true
            visualizer = created
        } catch (_: Throwable) {
            try {
                visualizer?.release()
            } catch (_: Throwable) {
            }
            visualizer = null
        }
        onDispose {
            try {
                visualizer?.enabled = false
                visualizer?.release()
            } catch (_: Throwable) {
            }
            level.floatValue = 0f
        }
    }

    if (!canVisualize) {
        val transition = rememberInfiniteTransition(label = "maniac_halo_pulse")
        val pulse by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "maniac_halo_pulse_value",
        )
        if (!isPlaying) return { 0f }
        return { (0.18f + 0.16f * sin(pulse * PI.toFloat() * 2f)) }
    }

    return { level.floatValue }
}

private fun hasRecordAudio(context: Context): Boolean = try {
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED
} catch (_: Throwable) {
    false
}
