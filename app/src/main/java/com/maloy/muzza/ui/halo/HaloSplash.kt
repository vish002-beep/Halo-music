package com.maloy.muzza.ui.halo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import android.os.Build
import androidx.compose.ui.graphics.drawscope.rotate
import com.maloy.muzza.R
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val SplashGold = Color(0xFFD9A184)
private val SplashGoldHot = Color(0xFFFFF3E9)

/** The wordmark and the tagline, split so each piece can arrive on its own beat. */
private val SplashWordmark = listOf("H", "A", "L", "O")
private val SplashTagline = listOf("Your", "Music.", "Your", "Style.")

/**
 * The whole opening, in milliseconds. The launch cover stays up a little longer than this, so the
 * type is read for a moment after it has finished settling rather than being cut off mid-beat.
 */
private const val OPENING_MS = 3400

// Stages, as fractions of the opening. The letter lands, the logo's own band wraps around it, and
// the signature arrives early enough to be read rather than glimpsed on the way out.
private const val MARK_IN_END = 0.075f      // 180 ms: the H is fully there
private const val FOCUS_END = 0.15f         // 360 ms: and sharp
private const val RING_START = 0.04f        // 96 ms: the band sets off
private const val RING_BUILD_END = 0.30f    // 720 ms: it has come all the way round
private const val RING_SETTLE_END = 0.345f  // 828 ms: the few degrees of overshoot are gone
private const val GLINT_END = 0.44f         // 1056 ms: the light along the closed band fades
private const val WORD_START = 0.32f        // 768 ms: the H of the wordmark
private const val LETTER_STAGGER = 0.026f   // every letter after it sets off on its own beat
private const val LETTER_SPAN = 0.18f       // one letter's own arrival
private const val TAGLINE_START = 0.46f
private const val TAGLINE_STAGGER = 0.02f
private const val TAGLINE_SPAN = 0.15f
private const val CREDIT_START = 0.55f      // 1320 ms: the signature arrives
private const val CREDIT_END = 0.66f        // 1580 ms: and then stays at full strength

/** [value] as 0..1 between two stage marks. */
private fun stage(value: Float, start: Float, end: Float): Float =
    ((value - start) / (end - start)).coerceIn(0f, 1f)

/**
 * A short touch of light that peaks in the middle of a reveal and is gone by the end of it, so a
 * letter looks like it catches the key light as it lands rather than changing colour.
 */
private fun glint(now: Float, start: Float, span: Float): Float =
    (sin(stage(now, start, start + span).toDouble() * Math.PI) * 0.55).toFloat()

/**
 * A band of light walking across [count] pieces of text once per loop, brightest on the piece the
 * head is over. The arrival glint happens once; this keeps happening, so the type is never a still
 * picture for the rest of the cover. [landed] fades it in only after a piece has actually arrived.
 */
private fun sheen(motion: Float, index: Int, count: Int, landed: Float): Float {
    if (landed <= 0f || count <= 0) return 0f
    val centre = if (count == 1) 0.5f else index / (count - 1f)
    // The head starts and ends off the ends of the row, so the first and last letters are lit too.
    val head = motion * 1.7f - 0.35f
    val lit = (1f - abs(head - centre) / 0.20f).coerceIn(0f, 1f)
    return lit * lit * 0.85f * landed
}

/**
 * The logo's own orbit — the flat ellipse lying at -17° inside the mark's vector — laid around the
 * letter as a single band. [front] paints the lower half, which goes over the H; the other half is
 * painted behind it. Those two passes are the whole illusion: the same geometry in the same place
 * reads as a ribbon wrapped around a solid object instead of a circle drawn around a letter, and
 * the last frame of the opening is the app icon itself.
 *
 * Arithmetic on one float: no allocation, no brush, no effect, nothing to measure.
 */
private fun DrawScope.drawOrbitBand(now: Float, front: Boolean) {
    val rx = size.minDimension * 0.1886f
    val ry = size.minDimension * 0.0600f
    val center = Offset(size.width / 2f, size.height / 2f)
    val base = size.minDimension * 0.0149f
    val tilt = -17f

    val build = FastOutSlowInEasing.transform(stage(now, RING_START, RING_BUILD_END))
    val settle = FastOutSlowInEasing.transform(stage(now, RING_BUILD_END, RING_SETTLE_END))
    // A real band is laid on and clicks a few degrees past its seat before it comes to rest.
    val swept = if (build < 1f) 360f * build else 360f + 12f * (1f - settle)
    if (swept <= 0.3f) return

    val intro = 0.55f + 0.45f * (build * 3f).coerceAtMost(1f)
    // One glint swells and dies along the closed band. It replaces the old expanding ripple.
    val glint = 1f - FastOutSlowInEasing.transform(stage(now, RING_BUILD_END, GLINT_END))
    val backAlpha = (0.34f + 0.30f * glint) * intro
    val frontAlpha = (0.92f + 0.08f * glint) * intro
    val stroke = base * (1f + 0.35f * glint)
    val cap = if (build < 1f) StrokeCap.Round else StrokeCap.Butt

    // 0° is 3 o'clock and angles run clockwise, so 0..180° is the lower half of the ellipse: the
    // half that sits in front of the letter. The sweep starts at 9 o'clock and goes round the back
    // first, which is what makes it read as being laid on rather than filled in.
    val from = 180f
    val to = from + swept
    var angle = from
    while (angle < to - 0.01f) {
        val norm = ((angle % 360f) + 360f) % 360f
        val boundary = if (norm < 180f) 180f else 360f
        val end = minOf(to, angle + (boundary - norm))
        val mid = ((((angle + end) / 2f) % 360f) + 360f) % 360f
        if ((mid < 180f) == front) {
            rotate(degrees = tilt, pivot = center) {
                drawArc(
                    color = SplashGold.copy(alpha = if (front) frontAlpha else backAlpha),
                    startAngle = angle,
                    sweepAngle = end - angle,
                    useCenter = false,
                    topLeft = Offset(center.x - rx, center.y - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = stroke, cap = cap),
                )
            }
        }
        angle = end
    }

    // The head of the band, so the eye can follow it round instead of watching a line grow.
    if (build < 1f) {
        val head = (from + 360f * build) % 360f
        if ((head < 180f) == front) {
            val theta = head * (Math.PI / 180.0)
            val t = tilt * (Math.PI / 180.0)
            val dx = rx * cos(theta)
            val dy = ry * sin(theta)
            val hx = center.x + dx * cos(t) - dy * sin(t)
            val hy = center.y + dx * sin(t) + dy * cos(t)
            drawCircle(
                color = SplashGold.copy(alpha = (if (front) 0.95f else 0.45f) * intro),
                radius = base * 2.1f,
                center = Offset(hx.toFloat(), hy.toFloat()),
            )
        }
    }
}

/**
 * The launch surface — the HALO poster, drawn as one uninterrupted black field: mark, wordmark,
 * tagline, credit. Drawn on top of the app until the first frame of content is ready, then faded
 * out, so this is what the user sees every time rather than the system's small icon.
 *
 * The opening is the logo itself, with nothing from the library in it:
 *
 *  - the H arrives on black on its own, out of focus and a hair under full size;
 *  - the logo's own orbit — the flat ellipse lying at -17° in the mark's vector — is laid around
 *    it as one band, travelling behind the letter and then across the front of it, and clicks a
 *    couple of degrees past its seat before it settles. The last frame is the app icon;
 *  - one short glint runs along the sealed band, and the wordmark, the tagline and the signature
 *    follow, each reading the same clock.
 *
 * Everything animates through [graphicsLayer] blocks and a [Canvas] draw lambda, which means each
 * frame updates layer properties only: nothing recomposes, nothing re-measures, and the launch
 * cover cannot stutter even on a cold start while the app is still building its first screen.
 */
@Composable
fun HaloSplash(modifier: Modifier = Modifier) {
    // A single clock drives the whole opening, so no two parts can drift apart.
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        clock.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = OPENING_MS, easing = LinearEasing),
        )
    }

    // A slow halo behind the mark. Its alpha is read inside a layer block, so the breathing costs
    // nothing per frame either.
    val glow = rememberInfiniteTransition(label = "halo_opening_glow")
    val glowAlpha = glow.animateFloat(
        initialValue = 0.18f,
        targetValue = 0.40f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_opening_glow_alpha",
    )

    // A second, slower clock that never stops. Once the opening has settled, the type keeps moving
    // on this one: letters float on their own phases, a band of light walks along the wordmark and
    // the signature breathes. It is one float read inside graphicsLayer blocks, so a longer
    // opening with more motion still costs nothing per frame.
    val motion = rememberInfiniteTransition(label = "halo_opening_motion")
    val drift = motion.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "halo_opening_drift",
    )

    // The focus pull, as a short ladder of pre-built blur effects instead of one effect allocated
    // per frame. The effect only exists from Android 12, so the ladder is empty below it and the
    // letter simply arrives sharp rather than the splash throwing on a device that cannot blur.
    val density = LocalDensity.current
    val focusLadder: List<RenderEffect?> = remember(density) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return@remember emptyList()
        val maxBlurPx = with(density) { 15.dp.toPx() }
        listOf(0f, 0.18f, 0.36f, 0.58f, 0.80f, 1f).map { step ->
            if (step == 0f) null
            else BlurEffect(maxBlurPx * step, maxBlurPx * step, TileMode.Clamp)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val markSize = (maxWidth * 0.42f).coerceIn(120.dp, 200.dp)

        Column(
            modifier = Modifier.padding(bottom = 70.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // A fixed box, so the ring and the glow cannot move the type as they grow.
            Box(
                modifier = Modifier.size(markSize * 2.2f),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(markSize * 1.9f)
                        .graphicsLayer {
                            alpha = glowAlpha.value * stage(clock.value, 0f, MARK_IN_END)
                        }
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    SplashGold.copy(alpha = 0.30f),
                                    SplashGold.copy(alpha = 0.06f),
                                    Color.Transparent,
                                )
                            )
                        )
                )

                // The mark is the render itself now: the bevel, the glow and the orbit band are
                // painted into the artwork, so the splash shows exactly the logo the launcher
                // does instead of a simplified redraw of it.
                Image(
                    painter = painterResource(R.drawable.ic_halo_mark),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(width = markSize * 2.02f, height = markSize * 1.26f)
                        .graphicsLayer {
                            val now = clock.value
                            alpha = stage(now, 0f, MARK_IN_END)

                            // Straight up, a hair under size and sharpening: no stamp, no tilt.
                            val arrive = FastOutSlowInEasing.transform(stage(now, 0f, MARK_IN_END))
                            val start = lerp(0.94f, 1f, arrive)
                            scaleX = start
                            scaleY = start

                            if (focusLadder.isNotEmpty()) {
                                val focus = FastOutSlowInEasing.transform(stage(now, 0f, FOCUS_END))
                                val index = ((1f - focus) * (focusLadder.size - 1))
                                    .toInt()
                                    .coerceIn(0, focusLadder.size - 1)
                                renderEffect = focusLadder[index]
                            }
                        },
                )

            }

            Spacer(Modifier.height(34.dp))

            // The wordmark cascades instead of arriving as one slab: each letter rises out of a
            // slight tilt, swells a hair past its size and catches the light in turn. The letters
            // are laid out once and never re-measure; every frame is a layer update only.
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SplashWordmark.forEachIndexed { index, letter ->
                    val start = WORD_START + index * LETTER_STAGGER
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.graphicsLayer {
                            val now = clock.value
                            val local = FastOutSlowInEasing.transform(
                                stage(now, start, start + LETTER_SPAN)
                            )
                            // Visible early, so the letter is read while it is still moving.
                            alpha = stage(now, start, start + LETTER_SPAN * 0.55f)
                            // A longer fall on arrival, then a slow float on the letter's own
                            // phase: the wordmark is never allowed to become a static image.
                            val landed = stage(now, start + LETTER_SPAN, 1f)
                            val phase = (drift.value * 2f * Math.PI + index * 0.95).toFloat()
                            translationY = (1f - local) * 26.dp.toPx() +
                                sin(phase) * 2.6.dp.toPx() * landed
                            rotationZ = (1f - local) * -8f + cos(phase) * 1.2f * landed
                            val swell = 0.80f + 0.20f * local +
                                0.07f * sin(local * Math.PI).toFloat() +
                                0.025f * sin(phase) * landed
                            scaleX = swell
                            scaleY = swell
                        },
                    ) {
                        Text(
                            text = letter,
                            color = SplashGold,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Light,
                        )
                        // The same letter in key light, fading out as the gold takes over.
                        Text(
                            text = letter,
                            color = SplashGoldHot,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.Light,
                            modifier = Modifier.graphicsLayer {
                                val landed = stage(clock.value, start + LETTER_SPAN, 1f)
                                // The one-off arrival glint, then a light band that keeps crossing
                                // the wordmark for as long as the cover is up.
                                alpha = (glint(clock.value, start, LETTER_SPAN) +
                                    sheen(drift.value, index, SplashWordmark.size, landed))
                                    .coerceIn(0f, 1f)
                            },
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // The tagline follows word by word, each one sliding up and relaxing out of a wider
            // tracking, so it reads as a sentence being said rather than a block appearing.
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                SplashTagline.forEachIndexed { index, word ->
                    val start = TAGLINE_START + index * TAGLINE_STAGGER
                    Text(
                        text = word,
                        color = SplashGold.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        letterSpacing = 3.sp,
                        modifier = Modifier.graphicsLayer {
                            val now = clock.value
                            val reveal = FastOutSlowInEasing.transform(
                                stage(now, start, start + TAGLINE_SPAN)
                            )
                            val landed = stage(now, start + TAGLINE_SPAN, 1f)
                            // Each word then drifts and breathes on its own beat, out of step with
                            // its neighbours, so the line reads as being spoken.
                            val phase = (drift.value * 2f * Math.PI + index * 1.45).toFloat()
                            alpha = reveal * (0.84f + 0.16f * sin(phase) * landed)
                            translationY = (1f - reveal) * 16.dp.toPx() +
                                sin(phase) * 1.7.dp.toPx() * landed
                            scaleX = lerp(1.12f, 1f, reveal) *
                                (1f + 0.014f * sin(phase) * landed)
                        },
                    )
                }
            }
        }

        // The signature. It lands at 55% of the opening and then holds at full strength, so it is
        // on screen for well over a second before the cover starts to fade.
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 52.dp, start = 34.dp, end = 34.dp)
                .graphicsLayer {
                    alpha = FastOutSlowInEasing.transform(
                        stage(clock.value, CREDIT_START, CREDIT_END)
                    )
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .height(0.5.dp)
                    .graphicsLayer {
                        val reveal = FastOutSlowInEasing.transform(
                            stage(clock.value, CREDIT_START, CREDIT_END)
                        )
                        scaleX = reveal
                        // The rules breathe with the signature instead of sitting there inert.
                        val phase = (drift.value * 2f * Math.PI).toFloat()
                        alpha = 0.72f + 0.28f * (0.5f + 0.5f * sin(phase))
                        // Grows out of the signature towards the edge of the screen.
                        transformOrigin = TransformOrigin(1f, 0.5f)
                    }
                    .background(SplashGold.copy(alpha = 0.45f))
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 14.dp),
            ) {
                // The two lines meet from opposite sides, so the signature assembles itself.
                Text(
                    text = "MADE BY",
                    color = SplashGold.copy(alpha = 0.62f),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 3.2.sp,
                    modifier = Modifier.graphicsLayer {
                        val reveal = FastOutSlowInEasing.transform(
                            stage(clock.value, CREDIT_START, CREDIT_START + 0.08f)
                        )
                        alpha = reveal
                        translationY = (1f - reveal) * -8.dp.toPx()
                        scaleX = lerp(1.18f, 1f, reveal)
                    },
                )
                Spacer(Modifier.height(3.dp))
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "VISHRANTH",
                        color = SplashGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.6.sp,
                        modifier = Modifier.graphicsLayer {
                            val start = CREDIT_START + 0.03f
                            val reveal = FastOutSlowInEasing.transform(
                                stage(clock.value, start, start + 0.08f)
                            )
                            alpha = reveal
                            translationY = (1f - reveal) * 12.dp.toPx()
                            scaleX = lerp(1.14f, 1f, reveal)
                        },
                    )
                    // One pass of light across the name as it settles.
                    Text(
                        text = "VISHRANTH",
                        color = SplashGoldHot,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 2.6.sp,
                        modifier = Modifier.graphicsLayer {
                            // A first pass as the name lands, then the light keeps returning.
                            val landed = stage(clock.value, CREDIT_START, CREDIT_END)
                            alpha = (glint(clock.value, CREDIT_START + 0.03f, 0.12f) +
                                sheen(drift.value, 0, 1, landed))
                                .coerceIn(0f, 1f)
                        },
                    )
                }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(0.5.dp)
                    .graphicsLayer {
                        val reveal = FastOutSlowInEasing.transform(
                            stage(clock.value, CREDIT_START, CREDIT_END)
                        )
                        scaleX = reveal
                        // Half a beat behind its twin, so the pair pulses rather than blinks.
                        val phase = (drift.value * 2f * Math.PI + Math.PI).toFloat()
                        alpha = 0.72f + 0.28f * (0.5f + 0.5f * sin(phase))
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .background(SplashGold.copy(alpha = 0.45f))
            )
        }
    }
}
