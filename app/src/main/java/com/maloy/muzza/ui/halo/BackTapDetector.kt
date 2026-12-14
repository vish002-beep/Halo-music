package com.maloy.muzza.ui.halo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Back-Tap Quick Play — a double tap on the back of the phone starts a playlist.
 *
 * The sensor listener is registered only between [Lifecycle.Event.ON_RESUME] and
 * [Lifecycle.Event.ON_PAUSE] of the screen that hosts it, so it costs nothing while HALO is in the
 * background or off screen: no foreground service, no wakelock, no polling.
 */
object BackTapQuickPlay {
    /** Built-in smart mix: everything the listener has liked. */
    const val LikedMix = "@liked"

    /** Built-in smart mix: songs stored on this device. */
    const val LocalMix = "@local"

    /** Prefix of a saved choice that points at one of the user's own playlists. */
    const val PlaylistPrefix = "pl:"
}

/**
 * How hard the impulse has to be for the detector to count it. Low is the most selective, High the
 * easiest to trigger.
 */
enum class BackTapSensitivity(val zThreshold: Float) {
    LOW(13.5f),
    MEDIUM(9f),
    HIGH(5.8f),
}

/**
 * What a back tap is allowed to do when a song is already playing. A tap is a guess, and cutting a
 * song that is playing to start the quick-play list from its first track is the worst thing a guess
 * can do, so the listener decides how much the gesture is trusted mid-playback.
 */
enum class BackTapWhilePlaying {
    /** Start the quick-play playlist over whatever is playing. */
    ALWAYS,

    /** Ignore the tap while audio is playing; it still works from silence or from a pause. */
    PAUSED,

    /** Ask before replacing the song that is playing. */
    ASK,
}

/**
 * Ties a [BackTapDetector] to the host screen's lifecycle. The listener exists only while the
 * screen is resumed; it is unregistered on the very next pause event or when [enabled] turns off.
 */
@Composable
fun BackTapQuickPlayEffect(
    enabled: Boolean,
    sensitivity: BackTapSensitivity,
    onDoubleTap: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    DisposableEffect(enabled, sensitivity, lifecycleOwner) {
        if (!enabled) return@DisposableEffect onDispose { }
        val detector = BackTapDetector(context, sensitivity) { currentOnDoubleTap() }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> detector.start()
                Lifecycle.Event.ON_PAUSE -> detector.stop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Already on screen when the setting was switched on: start right away.
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            detector.start()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            detector.stop()
        }
    }
}

/**
 * Listens for two sharp impulses into the back of the phone.
 *
 * A finger tap and a dropped phone both produce a spike, so the accelerometer is fused with the
 * gyroscope and the raw accelerometer:
 *
 *  - [lastMotionAt] follows *sustained* handling: rotation above [GYRO_MOTION] or linear
 *    acceleration above [REST_LINEAR] only counts once it has lasted [MOTION_COMMIT_MS]. A tap's
 *    own shock lasts a couple of samples, so it can never wipe out the stillness that makes it
 *    valid, while a lift, a slide or a tilt keeps the phone "moving" throughout.
 *  - The first tap must come out of [REST_HOLD_MS] of that stillness.
 *  - The raw accelerometer vetoes free fall: while its smoothed magnitude is far below gravity the
 *    phone is in the air, and for [FREE_FALL_HOLD_MS] after that impulses are ignored — that is
 *    what a phone dropping onto its back looks like before the bounce.
 *  - An impulse has to arrive suddenly (a jump of [JERK_MIN] between two samples), which a gradual
 *    lift never does.
 *  - The gyroscope vetoes a tumble. A phone that is dropped, picked up or turned spins; a finger
 *    tapping the back does not. Rotation above [GYRO_ROTATE] cancels a pending pair, and no tap is
 *    taken for [STEADY_HOLD_MS] after it.
 *  - An impulse harder than [IMPACT_MAX] is a landing, not a finger. A table impact reads in the
 *    tens of g, a tap in the low tens at most.
 *  - The two taps have to hit with about the same force ([TAP_RATIO_MIN]–[TAP_RATIO_MAX]). One
 *    finger repeats itself; a landing and its rebound do not.
 *
 * Two impulses 70–560 ms apart are a double tap; after firing, everything is ignored for 0.9 s.
 */
private class BackTapDetector(
    context: Context,
    private val sensitivity: BackTapSensitivity,
    private val onDoubleTap: () -> Unit,
) : SensorEventListener {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val linearAcceleration =
        sensorManager?.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)
                ?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Throwable) {
        null
    }

    /** Low-passed gravity for the accelerometer fallback. */
    private val gravity = FloatArray(3)
    private var gravitySamples = 0

    /** Smoothed raw accelerometer magnitude; ~9.81 at rest, far less in free fall. */
    private var rawMagnitude = GRAVITY_EARTH

    /** Smoothed linear acceleration magnitude of quiet samples, used to spot handling. */
    private var motionEnergy = 0f

    /** Impulse of the previous sample, for the sharpness (jerk) test. */
    private var previousImpulse = 0f

    /** When sustained motion was last seen; stillness is measured from here. */
    private var lastMotionAt = 0L

    /** When the current burst of motion started, used to ignore one-off shocks. */
    private var motionStartAt = 0L

    private var lastImpulseAt = 0L
    private var firstTapAt = 0L
    private var cooldownUntil = 0L
    private var inAirUntil = 0L

    /** When the phone last turned fast enough to be a tumble and not a tap. */
    private var lastRotationAt = 0L

    /** Force of the first tap of a pending pair, for the "one finger repeats itself" test. */
    private var firstTapImpulse = 0f

    private var running = false

    fun start() {
        if (running) return
        val manager = sensorManager ?: return
        val impulseSensor = linearAcceleration ?: accelerometer ?: return
        running = true
        reset()
        try {
            manager.registerListener(this, impulseSensor, SensorManager.SENSOR_DELAY_FASTEST)
            // Raw accelerometer is read for gravity and free fall even when a linear sensor exists.
            if (impulseSensor !== accelerometer && accelerometer != null) {
                manager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            }
            gyroscope?.let {
                manager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
            }
        } catch (_: Throwable) {
            running = false
        }
    }

    fun stop() {
        if (!running) return
        running = false
        try {
            sensorManager?.unregisterListener(this)
        } catch (_: Throwable) {
        }
        reset()
    }

    private fun reset() {
        gravity[0] = 0f
        gravity[1] = 0f
        gravity[2] = 0f
        gravitySamples = 0
        rawMagnitude = GRAVITY_EARTH
        motionEnergy = 0f
        previousImpulse = 0f
        lastMotionAt = SystemClock.elapsedRealtime()
        motionStartAt = 0L
        lastImpulseAt = 0L
        firstTapAt = 0L
        cooldownUntil = 0L
        inAirUntil = 0L
        lastRotationAt = SystemClock.elapsedRealtime()
        firstTapImpulse = 0f
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_GYROSCOPE -> {
                val values = event.values
                val magnitude = sqrt(
                    values[0] * values[0] + values[1] * values[1] + values[2] * values[2]
                )
                val now = SystemClock.elapsedRealtime()
                if (magnitude > GYRO_ROTATE) {
                    // A tumbling phone is a falling or a handled phone. Whatever pair was waiting
                    // is not a double tap any more, and the next one has to start from rest.
                    lastRotationAt = now
                    firstTapAt = 0L
                    firstTapImpulse = 0f
                }
                trackMotion(now, magnitude > GYRO_MOTION)
            }

            Sensor.TYPE_LINEAR_ACCELERATION,
            Sensor.TYPE_ACCELEROMETER,
                -> {
                val values = event.values
                val raw = sqrt(
                    values[0] * values[0] + values[1] * values[1] + values[2] * values[2]
                )
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    rawMagnitude = rawMagnitude * 0.8f + raw * 0.2f
                    // Way below gravity means the phone is in the air; a fall must not count as
                    // a tap when it lands.
                    if (rawMagnitude < FREE_FALL_G) {
                        val now = SystemClock.elapsedRealtime()
                        inAirUntil = now + FREE_FALL_HOLD_MS
                        // Landing is handling too: stillness has to be earned again afterwards, so
                        // a bounce cannot pair with the impact spike.
                        lastMotionAt = now
                        motionStartAt = now
                        firstTapAt = 0L
                    }
                    if (linearAcceleration == null) {
                        // No dedicated linear sensor: remove the slow gravity term ourselves. The
                        // filter must be much slower than a tap, otherwise it eats the impulse.
                        for (axis in 0..2) {
                            gravity[axis] = gravity[axis] * GRAVITY_ALPHA +
                                values[axis] * (1f - GRAVITY_ALPHA)
                        }
                        if (gravitySamples < GRAVITY_WARMUP) {
                            gravitySamples++
                            return
                        }
                        onSample(
                            values[0] - gravity[0],
                            values[1] - gravity[1],
                            values[2] - gravity[2],
                        )
                    }
                } else {
                    onSample(values[0], values[1], values[2])
                }
            }
        }
    }

    /**
     * Stillness is judged on sustained motion only: a short shock (a tap, a jolt while landing)
     * starts [motionStartAt] but never counts until it has lasted [MOTION_COMMIT_MS], so the tap
     * that is being checked does not disqualify itself.
     */
    private fun trackMotion(now: Long, moving: Boolean) {
        if (!moving) {
            motionStartAt = 0L
            return
        }
        if (motionStartAt == 0L) motionStartAt = now
        if (now - motionStartAt >= MOTION_COMMIT_MS) lastMotionAt = now
    }

    private fun onSample(x: Float, y: Float, z: Float) {
        val now = SystemClock.elapsedRealtime()
        val magnitude = sqrt(x * x + y * y + z * z)
        val impulse = maxOf(abs(z), magnitude * 0.8f)
        // Stillness as it stood before this sample, so a tap cannot invalidate itself.
        val stillFor = now - lastMotionAt

        val threshold = sensitivity.zThreshold
        if (impulse < threshold * 0.7f) {
            // Only quiet samples feed the handling tracker; spikes are taps, not motion.
            motionEnergy = motionEnergy * 0.9f + magnitude * 0.1f
            trackMotion(now, motionEnergy > REST_LINEAR)
        }
        val previous = previousImpulse
        previousImpulse = impulse

        // A landing is not a tap. A finger on the back gives a few g; a phone meeting a table
        // gives tens, so a hard hit ends any pair and holds detection off until it has settled.
        if (impulse > IMPACT_MAX) {
            firstTapAt = 0L
            firstTapImpulse = 0f
            lastMotionAt = now
            motionStartAt = now
            inAirUntil = maxOf(inAirUntil, now + LANDING_HOLD_MS)
            return
        }

        if (impulse < threshold) return
        // A lift or a slide ramps up; a tap arrives as a jump between two samples.
        if (impulse - previous < JERK_MIN) return
        // Still falling, or only just landed.
        if (now < inAirUntil) return
        if (now < cooldownUntil) return
        // The gesture happens on a settled phone. A drop, a pickup or a turn spins the gyroscope
        // just before the hit, and that is exactly the case this line throws away.
        if (now - lastRotationAt < STEADY_HOLD_MS) return
        if (now - lastImpulseAt < IMPULSE_GAP_MS) return
        lastImpulseAt = now

        val first = firstTapAt
        val sameForce = firstTapImpulse > 0f &&
            impulse / firstTapImpulse in TAP_RATIO_MIN..TAP_RATIO_MAX
        if (first != 0L && now - first in TAP_WINDOW && sameForce) {
            firstTapAt = 0L
            firstTapImpulse = 0f
            cooldownUntil = now + COOLDOWN_MS
            pulseHaptic()
            onDoubleTap()
        } else {
            // The pair starts from a phone that was being held still: lifting, leaning or sliding
            // it never qualifies, because that motion is sustained and keeps the clock at zero.
            if (stillFor < REST_HOLD_MS) return
            firstTapAt = now
            firstTapImpulse = impulse
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    /** Two quick ticks, so a successful back tap feels like a confirmation, not a bump. */
    private fun pulseHaptic() {
        val device = vibrator ?: return
        try {
            // A longer first tick and a tighter gap: the pair reads as "heard you" instead of a
            // single muddy bump.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0L, 22L, 70L, 34L), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(longArrayOf(0L, 22L, 70L, 34L), -1)
            }
        } catch (_: Throwable) {
        }
    }

    private companion object {
        /**
         * Distance between the two impulses of one double tap. The window is a little longer at
         * both ends than the first pass: a slightly slower second tap used to be dropped, which
         * read as a gesture that only worked when you hurried it.
         */
        val TAP_WINDOW = 70L..560L

        /** Two crossings closer than this are one tap, not two. */
        const val IMPULSE_GAP_MS = 88L

        /**
         * A fired double tap cannot fire again for this long. Shorter than before, so a second
         * deliberate double tap is not swallowed, but long enough that one impact cannot fire twice.
         */
        const val COOLDOWN_MS = 900L

        /** How long the phone must already have been still before the first tap counts. */
        const val REST_HOLD_MS = 140L

        /** Motion has to last this long to count; a tap's shock does not. */
        const val MOTION_COMMIT_MS = 40L

        /** Minimum jump between two samples for an impulse to be a tap and not a lift. */
        const val JERK_MIN = 2.1f

        /** Linear acceleration above this, sustained, means the phone is being handled. */
        const val REST_LINEAR = 2.4f

        /** Rotation above this, sustained, means the phone is being turned. */
        const val GYRO_MOTION = 2.6f

        /** Rotation above this, even for one sample, means a tumble: no taps for a while. */
        const val GYRO_ROTATE = 4.0f

        /** How long after a tumble the phone must stay settled before a tap is accepted. */
        const val STEADY_HOLD_MS = 260L

        /** An impulse above this is an impact with a surface, not a finger on the back. */
        const val IMPACT_MAX = 40f

        /** How long detection stays off after a hard impact, so a bounce cannot fire. */
        const val LANDING_HOLD_MS = 450L

        /** The second tap hits with about the force of the first; a landing and a rebound do not. */
        const val TAP_RATIO_MIN = 0.45f
        const val TAP_RATIO_MAX = 2.4f

        /** Below this smoothed raw acceleration the phone is in the air, not in a hand. */
        const val FREE_FALL_G = 6.8f
        const val FREE_FALL_HOLD_MS = 800L

        /** Samples spent learning gravity before the fallback starts detecting. */
        const val GRAVITY_WARMUP = 25

        /** Slow enough that a tap is not mistaken for gravity. */
        const val GRAVITY_ALPHA = 0.94f

        const val GRAVITY_EARTH = 9.81f
    }
}
