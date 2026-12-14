package com.maloy.muzza.ui.halo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.sin
import kotlinx.coroutines.isActive

/*
 * The four built-in backgrounds HALO paints when the listener has not chosen a photo.
 *
 * Without one of these the home page and the player opened on flat black. Every option here is a
 * gradient or a soft shape drawn in code: no image, no asset, no cost per frame beyond the
 * gradient itself. All positions are fractions of the canvas, so the same look fills a phone, a
 * foldable and a tablet without stretching.
 *
 * Only Fluid reads the rotation sensor, and only while it is on screen and in the foreground.
 * Reduced motion and battery saver hold one still frame instead of running the loop.
 */

/** One of the four built-in lights. */
enum class HaloBackdropPreset(
    val id: String,
    val label: String,
    val description: String,
    val swatch: List<Color>,
    val gyro: Boolean = false,
) {
    Fluid(
        id = "fluid",
        label = "Fluid",
        description = "Slow liquid light in blue and violet; it leans as you turn the phone",
        swatch = listOf(Color(0xFF0D1018), Color(0xFF2A3C5C), Color(0xFF6E5BA8)),
        gyro = true,
    ),
    Minimal(
        id = "minimal",
        label = "Minimal",
        description = "One quiet wash and a thin accent line, almost still",
        swatch = listOf(Color(0xFF14130F), Color(0xFF1E1B15), Color(0xFFD8C4A0)),
    ),
    Ember(
        id = "ember",
        label = "Ember",
        description = "Warm brown light that breathes, with a low glow at the bottom",
        swatch = listOf(Color(0xFF1A1210), Color(0xFF3A2418), Color(0xFFD08A4E)),
    ),
    Aurora(
        id = "aurora",
        label = "Aurora",
        description = "Teal and violet ribbons that drift sideways, very slowly",
        swatch = listOf(Color(0xFF07100F), Color(0xFF1E4F52), Color(0xFF6E5BA8)),
    ),
    ;

    companion object {
        /**
         * Accepts both the id ("fluid") and the enum name ("Fluid"), in any case. Older builds
         * saved the enum name, so both forms must keep working.
         */
        fun fromId(id: String?): HaloBackdropPreset {
            val key = id?.trim().orEmpty()
            if (key.isEmpty()) return Ember
            return entries.firstOrNull {
                it.id.equals(key, ignoreCase = true) || it.name.equals(key, ignoreCase = true)
            } ?: Ember
        }
    }
}

private const val LOOP_MILLIS = 22_000
private const val TWO_PI = 6.2831855f

/** The one frame every still mode shows. */
private const val STILL_PHASE = 0.28f

/** How far the phone must turn to push the fluid light all the way to one side. */
private const val TILT_RANGE = 0.60f

/**
 * The chosen light, painted behind the home page and the player when no photo is set.
 *
 * The phase and the tilt are read inside the draw lambda only, so a moving backdrop repaints
 * layers instead of recomposing the screen around it.
 */
@Composable
fun HaloPresetBackdrop(
    preset: HaloBackdropPreset,
    modifier: Modifier = Modifier,
    accent: Color = LocalHaloAccent.current,
) {
    // A light that nobody is looking at costs frames and, for Fluid, sensor reads. It stops on
    // the lock screen and when another app is in front, and picks up again on resume.
    val still = rememberHaloStill() || !rememberHaloForeground()
    val phase = rememberHaloPhase(moving = !still)
    val tilt = rememberHaloTilt(enabled = !still && preset.gyro)

    Canvas(modifier = modifier) {
        val p = phase.value
        when (preset) {
            HaloBackdropPreset.Fluid -> drawFluid(p, tilt.x, tilt.y, accent)
            HaloBackdropPreset.Minimal -> drawMinimal(p)
            HaloBackdropPreset.Ember -> drawEmber(p)
            HaloBackdropPreset.Aurora -> drawAurora(p)
        }
    }
}

/* ------------------------------------------------------------------------------------------- */
/* Motion                                                                                      */
/* ------------------------------------------------------------------------------------------- */

/**
 * One slow loop, read at draw time.
 *
 * The phase is advanced by the frame clock itself, not by a Compose animation spec. A running
 * animation can be held by a parent that does not recompose, and a held phase is exactly what
 * made the light look frozen; this writes one float per frame, and only the draw lambda reads
 * it. With [moving] false nothing ticks at all and one still frame is held.
 */
@Composable
private fun rememberHaloPhase(moving: Boolean): State<Float> {
    val phase = remember { mutableFloatStateOf(STILL_PHASE) }

    LaunchedEffect(moving) {
        if (!moving) {
            phase.floatValue = STILL_PHASE
            return@LaunchedEffect
        }
        val started = SystemClock.elapsedRealtime()
        while (isActive) {
            val elapsed = SystemClock.elapsedRealtime() - started
            phase.floatValue = (elapsed % LOOP_MILLIS).toFloat() / LOOP_MILLIS
            withFrameMillis { }
        }
    }

    return phase
}

/** Tilt from -1 to 1 on each axis, published as state that only the draw lambda reads. */
@Stable
private class HaloTilt {
    var x by mutableFloatStateOf(0f)
    var y by mutableFloatStateOf(0f)
}

/**
 * Reads the rotation sensor while the backdrop is on screen and the screen is in the foreground.
 * It is registered on resume, removed on pause and stop, and removed again on dispose.
 */
@Composable
private fun rememberHaloTilt(enabled: Boolean): HaloTilt {
    val tilt = remember { HaloTilt() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner, enabled) {
        if (!enabled) {
            tilt.x = 0f
            tilt.y = 0f
            return@DisposableEffect onDispose { }
        }

        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: manager?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        if (manager == null || sensor == null) {
            return@DisposableEffect onDispose { }
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                try {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                } catch (_: Throwable) {
                    return
                }
                tilt.x = (-orientation[2] / TILT_RANGE).coerceIn(-1f, 1f)
                tilt.y = (orientation[1] / TILT_RANGE).coerceIn(-1f, 1f)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        var registered = false
        fun start() {
            if (registered) return
            registered = true
            try {
                // The light moves by a few percent: the UI rate is more than enough.
                manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            } catch (_: Throwable) {
                registered = false
            }
        }

        fun stop() {
            if (!registered) return
            registered = false
            runCatching { manager.unregisterListener(listener) }
        }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> start()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) start()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            stop()
        }
    }

    return tilt
}

/** True when the system asks for no animation, or the phone is saving battery. */
@Composable
private fun rememberHaloStill(): Boolean {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scaleOff = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) == 0f
        }.getOrDefault(false)
    }
    var saving by remember { mutableStateOf(readPowerSave(context)) }

    DisposableEffect(context, lifecycleOwner) {
        // The mode can change while the app is not in front, so it is read again on resume.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) saving = readPowerSave(context)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return scaleOff || saving
}

private fun readPowerSave(context: Context): Boolean =
    runCatching {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode
    }.getOrNull() == true

/* ------------------------------------------------------------------------------------------- */
/* The four lights                                                                             */
/* ------------------------------------------------------------------------------------------- */

private fun wave(phase: Float, offset: Float): Float = sin((phase + offset) * TWO_PI)

/** A soft round pool of colour; the gradient itself is the shape. */
private fun DrawScope.pool(color: Color, cx: Float, cy: Float, radius: Float, alpha: Float) {
    if (radius <= 0f || alpha <= 0f) return
    val center = Offset(cx, cy)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}

/** A pool stretched into a band, used for the aurora ribbons. */
private fun DrawScope.band(
    cx: Float,
    cy: Float,
    rx: Float,
    ry: Float,
    color: Color,
    alpha: Float,
) {
    if (rx <= 0f || ry <= 0f || alpha <= 0f) return
    val center = Offset(cx, cy)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = kotlin.math.max(rx, ry),
        ),
        topLeft = Offset(cx - rx, cy - ry),
        size = Size(rx * 2f, ry * 2f),
    )
}

/**
 * Fluid: liquid blue and violet light that moves on its own and leans with the phone. Each pool
 * has its own depth, so a tilt separates them instead of sliding one flat picture.
 */
private fun DrawScope.drawFluid(phase: Float, tiltX: Float, tiltY: Float, accent: Color) {
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF0D1018), Color(0xFF151D2C), Color(0xFF0A0D14)),
        )
    )
    val w = size.width
    val h = size.height
    val m = size.minDimension
    val push = m * 0.12f

    // Each pool travels about a tenth of the screen on its own sine, so the light visibly flows
    // instead of sitting still. The depths differ, so a tilt separates the pools.
    pool(
        color = accent,
        cx = w * (0.30f + 0.13f * wave(phase, 0f)) + tiltX * push * 0.6f,
        cy = h * (0.25f + 0.10f * wave(phase, 0.30f)) + tiltY * push * 0.6f,
        radius = m * (0.92f + 0.06f * wave(phase, 0.15f)),
        alpha = 0.26f,
    )
    pool(
        color = Color(0xFF3E7FA0),
        cx = w * (0.74f + 0.15f * wave(phase, 0.45f)) + tiltX * push,
        cy = h * (0.52f + 0.10f * wave(phase, 0.70f)) + tiltY * push,
        radius = m * (0.82f + 0.05f * wave(phase, 0.55f)),
        alpha = 0.22f,
    )
    pool(
        color = Color(0xFF6E5BA8),
        cx = w * (0.46f + 0.14f * wave(phase, 0.80f)) + tiltX * push * 1.4f,
        cy = h * (0.82f + 0.08f * wave(phase, 0.15f)) + tiltY * push * 1.4f,
        radius = m * 0.74f,
        alpha = 0.20f,
    )
    // A thin sheen on top: the light that makes it read as liquid instead of a blur.
    pool(
        color = Color(0xFFCDE3FF),
        cx = w * (0.50f + 0.18f * wave(phase, 0.60f)) + tiltX * push * 2.2f,
        cy = h * (0.44f + 0.12f * wave(phase, 0.90f)) + tiltY * push * 2.2f,
        radius = m * 0.44f,
        alpha = 0.10f,
    )
}

/** Minimal: one warm wash and a single accent line. Barely moves. */
private fun DrawScope.drawMinimal(phase: Float) {
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF14130F), Color(0xFF10100D), Color(0xFF0B0A09)),
        )
    )
    val w = size.width
    val h = size.height
    val m = size.minDimension
    pool(
        color = Color(0xFFD8C4A0),
        cx = w * (0.72f + 0.006f * wave(phase, 0f)),
        cy = h * (0.14f + 0.005f * wave(phase, 0.4f)),
        radius = m * 0.85f,
        alpha = 0.10f,
    )
    pool(
        color = Color(0xFFB9A583),
        cx = w * (0.20f + 0.006f * wave(phase, 0.6f)),
        cy = h * (0.72f + 0.004f * wave(phase, 0.2f)),
        radius = m * 0.70f,
        alpha = 0.05f,
    )
    // The rule: one hairline, low and quiet, that makes the page feel composed.
    drawRect(
        color = Color(0xFFD8C4A0).copy(alpha = 0.30f),
        topLeft = Offset(w * 0.08f, h * 0.235f),
        size = Size(w * 0.22f, 1f),
    )
}

/** Ember: warm brown light with a low glow, breathing slowly. */
private fun DrawScope.drawEmber(phase: Float) {
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF1A1210), Color(0xFF241914), Color(0xFF0C0908)),
        )
    )
    val w = size.width
    val h = size.height
    val m = size.minDimension
    pool(
        color = Color(0xFFD08A4E),
        cx = w * (0.24f + 0.04f * wave(phase, 0f)),
        cy = h * (0.20f + 0.03f * wave(phase, 0.35f)),
        radius = m * 0.88f,
        alpha = 0.17f,
    )
    pool(
        color = Color(0xFFB4713F),
        cx = w * (0.78f + 0.04f * wave(phase, 0.55f)),
        cy = h * (0.58f + 0.03f * wave(phase, 0.80f)),
        radius = m * 0.72f,
        alpha = 0.13f,
    )
    // The low glow: the ember that sits under the cards.
    pool(
        color = Color(0xFFE8A063),
        cx = w * (0.50f + 0.03f * wave(phase, 0.90f)),
        cy = h * (1.02f + 0.02f * wave(phase, 0.20f)),
        radius = m * 0.95f,
        alpha = 0.15f,
    )
}

/** Aurora: three ribbons that drift sideways at different speeds. */
private fun DrawScope.drawAurora(phase: Float) {
    drawRect(
        Brush.verticalGradient(
            listOf(Color(0xFF07100F), Color(0xFF0C1722), Color(0xFF0A0C16)),
        )
    )
    val w = size.width
    val h = size.height
    val rx = w * 0.95f
    val ry = h * 0.17f
    band(w * (0.44f + 0.07f * wave(phase, 0f)), h * (0.24f + 0.03f * wave(phase, 0.30f)), rx, ry, Color(0xFF4FBF9A), 0.20f)
    band(w * (0.56f + 0.07f * wave(phase, 0.40f)), h * (0.42f + 0.03f * wave(phase, 0.70f)), rx, ry * 0.9f, Color(0xFF6E5BA8), 0.18f)
    band(w * (0.50f + 0.06f * wave(phase, 0.75f)), h * (0.62f + 0.03f * wave(phase, 0.10f)), rx, ry * 0.8f, Color(0xFF3E77C8), 0.14f)
    // One soft star of light near the top, so the top of the page is never empty.
    pool(Color(0xFFBFE6DC), w * 0.62f, h * 0.10f, size.minDimension * 0.55f, 0.07f)
}
