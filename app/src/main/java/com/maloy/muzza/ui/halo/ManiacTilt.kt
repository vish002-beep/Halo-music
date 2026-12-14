package com.maloy.muzza.ui.halo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.utils.rememberPreference
import kotlin.math.abs

/**
 * Shared tilt state for the album cover and the 3D spatial player.
 *
 * [targetX]/[targetY] are written by the sensor listener and by finger drags; [rotationX] and
 * [rotationY] are the spring-smoothed values every `graphicsLayer` reads at draw time, so a moving
 * phone repaints layers instead of recomposing the player.
 */
@Stable
class ManiacTilt {
    /** Ceiling of the lean, in degrees. Set by the Tilt range setting; see [MAX_DEGREES]. */
    var maxDegrees by mutableFloatStateOf(MAX_DEGREES)

    var targetX by mutableFloatStateOf(0f)
    var targetY by mutableFloatStateOf(0f)
    var restX by mutableFloatStateOf(0f)
    var restY by mutableFloatStateOf(0f)
    var rotationX by mutableFloatStateOf(0f)
    var rotationY by mutableFloatStateOf(0f)
    var dragging by mutableFloatStateOf(0f)

    /** True once the resting baseline has been captured and the artwork follows the phone. */
    var calibrated by mutableFloatStateOf(0f)

    /** 1 while a seek-bar drag owns the player: the controls are levelled out meanwhile. */
    var seeking by mutableFloatStateOf(0f)

    /** Park the tilt at level while the timeline is dragged, instead of fighting the finger. */
    fun beginSeek() {
        seeking = 1f
        targetX = 0f
        targetY = 0f
    }

    /** Hand the tilt back to the phone once the seek drag ends; the spring does the rest. */
    fun endSeek() {
        if (seeking == 0f) return
        seeking = 0f
        targetX = restX
        targetY = restY
    }

    companion object {
        /**
         * Ceiling of the tilt, in degrees, for both the phone and a finger drag. The spatial
         * layers scale this down for their own, shallower, parallax.
         */
        const val MAX_DEGREES = 20f

        /** The range the Tilt range setting offers, in degrees. 20 is the default. */
        const val MIN_TILT_DEGREES = 10
        const val MAX_TILT_DEGREES = 35

        /**
         * A real wrist tilt — this many degrees away from how the phone is being held — takes the
         * artwork to its ceiling. Even at 16° this was still a hair trigger on the cover: the
         * phone barely rolled and the artwork was already halfway over. At 32° the lightest tilt
         * was still too much, so the full lean now needs a deliberate 55° of hand, and small
         * tremors are read as breathing, not as tilt.
         */
        internal const val FULL_LEAN_DEGREES = 55f

        /**
         * How much of the raw sensor delta survives at the given ceiling. The travel from level to
         * the ceiling stays [FULL_LEAN_DEGREES] at every setting, so dialling the range up makes
         * the lean longer instead of making the same wrist movement faster.
         */
        internal fun sensorGain(ceilingDegrees: Float) = ceilingDegrees / FULL_LEAN_DEGREES

        /** Weight of the newest sample in the low-pass. Higher = snappier, lower = smoother. */
        internal const val LOW_PASS = 0.085f

        /** Values inside this band are treated as level, so the cover never shimmers at rest. */
        internal const val DEAD_ZONE = 1.1f

        /**
         * Largest change between two samples that still counts as "holding still" during the
         * opening calibration. One hand movement mid-calibration used to skew the whole level
         * reference, which left the cover leaning from the first frame.
         */
        internal const val CALIBRATION_STILL_DEGREES = 2.5f

        /**
         * Per-event pull of the resting baseline toward the current angle while the phone is
         * almost still. This is the drift correction: change how you hold the phone and the
         * level position follows within a few seconds instead of leaving the cover stuck tilted.
         */
        internal const val RECENTER = 0.0032f

        /** How close to level counts as "still" for the recentring above. */
        internal const val REST_BAND = 1.2f

        /**
         * Sensor events averaged into the opening baseline. One sample can be a transient from
         * the phone moving in your hand as the player opens; fourteen make the level reference
         * steady enough that the cover never starts out tipped.
         */
        internal const val CALIBRATION_EVENTS = 20
    }
}

@Composable
fun rememberManiacTilt(enabled: Boolean): ManiacTilt {
    val state = remember { ManiacTilt() }
    // The ceiling is the listener's own setting: the artwork may lean the full 20° (or more), but
    // the speed per degree of hand movement does not change when the range does.
    val (rangeDegrees) = rememberPreference(HaloExtra.TiltRangeKey, 20)
    val ceiling = rangeDegrees
        .coerceIn(ManiacTilt.MIN_TILT_DEGREES, ManiacTilt.MAX_TILT_DEGREES)
        .toFloat()
    SideEffect { state.maxDegrees = ceiling }
    val rotationX by animateFloatAsState(
        targetValue = state.targetX,
        // One notch firmer than the first calm pass. Low stiffness lagged behind the hand and the
        // cover felt heavy, so the spring now keeps up with a slow lean and still lands without
        // overshoot; damping is just under 1 so the last degree settles without a wobble.
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "maniac_tilt_x",
    )
    val rotationY by animateFloatAsState(
        targetValue = state.targetY,
        // Same spring on both axes, so a diagonal lean does not arrive in two steps.
        animationSpec = spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "maniac_tilt_y",
    )
    // Published back into the holder so graphicsLayer lambdas can read them at draw time.
    SideEffect {
        state.rotationX = rotationX
        state.rotationY = rotationY
    }
    if (enabled) {
        ManiacTiltSensor(state = state)
    } else {
        SideEffect {
            state.targetX = 0f
            state.targetY = 0f
            state.restX = 0f
            state.restY = 0f
            state.calibrated = 0f
        }
    }
    return state
}

@Composable
private fun ManiacTiltSensor(state: ManiacTilt) {
    val context = LocalContext.current
    DisposableEffect(state) {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        // The rotation vector is the fused, gravity-referenced attitude. The game rotation vector
        // is the same attitude without the magnetometer, so it is steadier on phones whose compass
        // is noisy; it is the fallback when the full vector is missing. With neither, the tilt is
        // touch-only, which is exactly what the drag path already does.
        val sensor = manager?.let {
            it.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
                ?: it.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        }
        if (manager == null || sensor == null) {
            state.calibrated = 1f
            return@DisposableEffect onDispose { }
        }
        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var basePitch = 0f
        var baseRoll = 0f
        var sumPitch = 0f
        var sumRoll = 0f
        var lastPitch = 0f
        var lastRoll = 0f
        var hasLast = false
        var samples = 0
        var filteredX = 0f
        var filteredY = 0f
        var reliable = true

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != sensor.type) return
                if (!reliable) {
                    // The fused attitude lost its reference (or the compass was disturbed). Throw
                    // the old level away and capture a fresh one from the next steady samples.
                    samples = 0
                    sumPitch = 0f
                    sumRoll = 0f
                    return
                }
                try {
                    SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                    SensorManager.getOrientation(rotationMatrix, orientation)
                } catch (_: Throwable) {
                    return
                }
                val pitch = Math.toDegrees(orientation[1].toDouble()).toFloat()
                val roll = Math.toDegrees(orientation[2].toDouble()).toFloat()

                if (samples < ManiacTilt.CALIBRATION_EVENTS) {
                    // A sample that jumps is the hand still settling, not the level: start the
                    // average over rather than baking the movement into the baseline.
                    if (hasLast &&
                        (abs(normalizeDegrees(pitch - lastPitch)) > ManiacTilt.CALIBRATION_STILL_DEGREES ||
                                abs(normalizeDegrees(roll - lastRoll)) > ManiacTilt.CALIBRATION_STILL_DEGREES)
                    ) {
                        samples = 0
                        sumPitch = 0f
                        sumRoll = 0f
                    }
                    lastPitch = pitch
                    lastRoll = roll
                    hasLast = true
                    sumPitch += pitch
                    sumRoll += roll
                    samples++
                    if (samples == ManiacTilt.CALIBRATION_EVENTS) {
                        basePitch = sumPitch / samples
                        baseRoll = sumRoll / samples
                        filteredX = 0f
                        filteredY = 0f
                        state.calibrated = 1f
                    }
                    // Nothing is published while calibrating: the cover opens perfectly level.
                    return
                }

                val gain = ManiacTilt.sensorGain(state.maxDegrees)
                val deltaPitch = normalizeDegrees(pitch - basePitch) * gain
                val deltaRoll = normalizeDegrees(roll - baseRoll) * gain

                filteredX = filteredX * (1f - ManiacTilt.LOW_PASS) + (-deltaPitch) * ManiacTilt.LOW_PASS
                filteredY = filteredY * (1f - ManiacTilt.LOW_PASS) + deltaRoll * ManiacTilt.LOW_PASS

                if (state.dragging == 0f &&
                    abs(filteredX) < ManiacTilt.REST_BAND &&
                    abs(filteredY) < ManiacTilt.REST_BAND
                ) {
                    // Slow, invisible recalibration of the level reference.
                    basePitch = normalizeDegrees(basePitch - deltaPitch * ManiacTilt.RECENTER)
                    baseRoll = normalizeDegrees(baseRoll - deltaRoll * ManiacTilt.RECENTER)
                }

                val x = deadZone(filteredX).coerceIn(-state.maxDegrees, state.maxDegrees)
                val y = deadZone(filteredY).coerceIn(-state.maxDegrees, state.maxDegrees)
                state.restX = x
                state.restY = y
                if (state.dragging == 0f && state.seeking == 0f) {
                    state.targetX = x
                    state.targetY = y
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                reliable = accuracy != SensorManager.SENSOR_STATUS_UNRELIABLE
                if (!reliable) {
                    // The reference is gone; the cover levels out instead of holding an angle
                    // derived from an attitude the phone no longer believes.
                    state.calibrated = 0f
                    state.restX = 0f
                    state.restY = 0f
                    if (state.dragging == 0f) {
                        state.targetX = 0f
                        state.targetY = 0f
                    }
                }
            }
        }
        try {
            manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        } catch (_: Throwable) {
            state.calibrated = 1f
            return@DisposableEffect onDispose { }
        }
        onDispose {
            try {
                manager.unregisterListener(listener)
            } catch (_: Throwable) {
            }
            state.calibrated = 0f
        }
    }
}

private fun normalizeDegrees(value: Float): Float {
    var degrees = value % 360f
    if (degrees > 180f) degrees -= 360f
    if (degrees < -180f) degrees += 360f
    return degrees
}

/**
 * Collapses the last fraction of a degree around level to zero, keeping the sign elsewhere.
 *
 * The band is eased into instead of subtracted: taking the band's width off the value made the
 * cover jump the moment the hand left dead centre and only then track, which is what made small
 * movements feel like steps. Now response rises smoothly from zero across the band.
 */
private fun deadZone(value: Float): Float {
    val magnitude = abs(value)
    if (magnitude <= ManiacTilt.DEAD_ZONE) return 0f
    val ease = ((magnitude - ManiacTilt.DEAD_ZONE) / (ManiacTilt.DEAD_ZONE * 4f))
        .coerceIn(0f, 1f)
    return value * ease
}

/**
 * Finger drag on the cover. It observes in the Initial pass and never consumes, so the existing
 * skip-swipe, tap and double-tap gestures keep working; only a mostly-vertical pull is read as a
 * tilt so a horizontal skip swipe does not also tip the artwork.
 */
fun Modifier.maniacTiltDrag(state: ManiacTilt): Modifier = this.pointerInput(state) {
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial)
                .changes
                .firstOrNull { it.pressed }
                ?: continue
            state.dragging = 1f
            var travelX = 0f
            var travelY = 0f
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                travelX += change.positionChange().x
                travelY += change.positionChange().y
                if (abs(travelY) >= abs(travelX) * 0.8f) {
                    val width = size.width.coerceAtLeast(1)
                    val height = size.height.coerceAtLeast(1)
                    // A pull across most of the cover leans it only part of the way; throwing
                    // the cover to the stop on a short flick felt as jumpy as the old sensor.
                    val ceiling = state.maxDegrees
                    state.targetY =
                        (travelX / width * ceiling * 0.85f)
                            .coerceIn(-ceiling, ceiling)
                    state.targetX =
                        (-travelY / height * ceiling * 0.85f)
                            .coerceIn(-ceiling, ceiling)
                }
            }
            state.dragging = 0f
            // Hand the artwork back to the phone without a jump: the sensor keeps its own level
            // reference, so the spring returns to wherever the phone is actually being held.
            state.targetX = state.restX
            state.targetY = state.restY
        }
    }
}

/**
 * Laminated glass reflection: a diagonal specular band whose position follows the current tilt,
 * so the cover catches light as the phone moves. The band travels further at the steeper angle
 * and a second, narrower highlight sweeps across it. Drawn on top of the artwork; three cheap
 * gradient passes, no allocation per frame beyond the brushes.
 */
@Composable
fun ManiacGloss(
    tilt: ManiacTilt,
    modifier: Modifier = Modifier,
    accent: Color = Color.White,
) {
    Canvas(modifier = modifier) {
        val ceiling = tilt.maxDegrees.coerceAtLeast(1f)
        val leanX = tilt.rotationX / ceiling
        val leanY = tilt.rotationY / ceiling
        val shiftX = size.width * 0.75f * leanY
        val shiftY = size.height * 0.75f * leanX
        val band = size.maxDimension * 0.55f
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.18f),
                    accent.copy(alpha = 0.055f),
                    Color.Transparent,
                ),
                start = Offset(size.width * 0.1f + shiftX, -band * 0.2f + shiftY),
                end = Offset(size.width * 1.0f + shiftX, band + shiftY),
            ),
        )
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.06f),
                    Color.Transparent,
                ),
                start = Offset(-band + shiftX * 0.6f, size.height * 0.2f),
                end = Offset(size.width * 0.7f + shiftX * 0.6f, size.height + shiftY),
            ),
        )
        // A thin, bright edge of the sheet: the light that catches the glass rim as it leans.
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    accent.copy(alpha = 0.15f),
                    Color.Transparent,
                ),
                start = Offset(size.width * (0.15f + 0.45f * leanY), 0f),
                end = Offset(size.width * (0.55f + 0.45f * leanY), size.height),
            ),
        )
    }
}
