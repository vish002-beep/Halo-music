package com.maloy.muzza.ui.halo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Maniac mode — the app's optional "showcase" motion layer.
 *
 * Everything here is gated on this flag: when it is off no transition, no infinite animation and
 * no particle canvas is composed at all, so the default app costs exactly what it did before.
 * When it is on, every effect runs on the GPU through `graphicsLayer` transforms and Canvas
 * drawing — never on list item sizes, paddings or layout — so scrolling stays at frame rate.
 */
val LocalManiacMode = staticCompositionLocalOf { false }

object Maniac {
    /** Heavy jelly: visibly elastic, settles fast. */
    val press = spring<Float>(dampingRatio = 0.34f, stiffness = 900f)

    /** Cinematic entry: a low-bounce spring, the kind that overshoots once and stops. */
    val reveal = spring<Float>(dampingRatio = 0.58f, stiffness = Spring.StiffnessLow)

    /** Mini player → full player: slow, bouncy, unmistakably alive. */
    val morph = spring<Float>(dampingRatio = 0.36f, stiffness = Spring.StiffnessLow)
}

/**
 * A press that reads as jelly: the control squishes wider than it shrinks, springs back with an
 * overshoot and gives a light haptic tick. It listens on the Initial pointer pass and never
 * consumes the event, so the existing click handlers keep working untouched.
 */
@Composable
fun Modifier.maniacPress(
    enabled: Boolean = LocalManiacMode.current,
    depth: Float = 0.93f,
): Modifier {
    if (!enabled) return this
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) depth else 1f,
        animationSpec = Maniac.press,
        label = "maniac_press",
    )
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(pressed) {
        if (pressed) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    return this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val nowPressed = event.changes.any { it.pressed }
                    if (nowPressed != pressed) pressed = nowPressed
                }
            }
        }
        .graphicsLayer {
            // Read in the draw phase: pressing a row never recomposes the list it lives in.
            scaleY = scale
            scaleX = 1f + (scale - 1f) * 1.35f
        }
}

/**
 * A staggered entrance for shelves and cards: each item rises from slightly below, un-tilts from a
 * shallow 3D angle and settles with one soft bounce. [index] staggers the row so a shelf cascades
 * instead of appearing in one block.
 */
@Composable
fun Modifier.maniacReveal(
    index: Int = 0,
    enabled: Boolean = LocalManiacMode.current,
): Modifier {
    if (!enabled) return this
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index.coerceIn(0, 10) * 45).toLong())
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = Maniac.reveal,
        label = "maniac_reveal",
    )
    return this.graphicsLayer {
        alpha = progress
        translationY = (1f - progress) * 42.dp.toPx()
        val s = 0.94f + 0.06f * progress
        scaleX = s
        scaleY = s
        rotationX = (1f - progress) * -10f
        cameraDistance = 20f * density
    }
}

/**
 * A whole-screen entrance for the player: the screen springs forward from a slightly smaller,
 * darker card. Used on the full player and the mini player so opening and closing both read as
 * one continuous motion.
 */
@Composable
fun Modifier.maniacScreenEnter(
    enabled: Boolean = LocalManiacMode.current,
): Modifier {
    if (!enabled) return this
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val progress by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = Maniac.morph,
        label = "maniac_screen_enter",
    )
    return this.graphicsLayer {
        alpha = 0.35f + 0.65f * progress
        val s = 0.90f + 0.10f * progress
        scaleX = s
        scaleY = s
        translationY = (1f - progress) * 26.dp.toPx()
        cameraDistance = 18f * density
    }
}

/**
 * The album art as a physical object: a slow three-dimensional sway while music plays, and a
 * deeper glow behind it. Purely a `graphicsLayer` transform, so it never triggers layout.
 */
@Composable
fun Modifier.maniacArtSway(
    playing: Boolean,
    enabled: Boolean = LocalManiacMode.current,
): Modifier {
    // No sway while the app is behind another window: the cover is not on screen then, and the
    // endless transform would keep a redraw alive for nothing.
    if (!enabled || !rememberHaloForeground()) return this
    val transition = rememberInfiniteTransition(label = "maniac_art_sway")
    val tilt by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (playing) 7000 else 11000, easing = FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse,
        ),
        label = "maniac_art_tilt",
    )
    return this.graphicsLayer {
        rotationY = tilt * 5f
        rotationX = tilt * -2.5f
        cameraDistance = 22f * density
    }
}

/**
 * The Maniac Mode switch moment: three rose-gold rings burst outward from the middle of the
 * screen over a warm flash, then everything fades. It is a single Canvas pass for under a second,
 * so turning the mode on is a moment, not a cost.
 */
@Composable
fun ManiacShockwave(
    playing: Boolean,
    onFinished: () -> Unit,
) {
    if (!playing) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(playing) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1100, easing = LinearOutSlowInEasing))
        onFinished()
    }
    val gold = LocalHaloAccent.current
    Popup(properties = PopupProperties(focusable = false, clippingEnabled = false)) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = progress.value
            drawRect(
                color = gold.copy(alpha = (1f - p) * 0.10f),
            )
            repeat(3) { ring ->
                val local = (p - ring * 0.16f).coerceIn(0f, 1f)
                if (local <= 0f) return@repeat
                val radius = size.minDimension * (0.06f + 0.66f * local)
                drawCircle(
                    color = gold.copy(alpha = (1f - local) * 0.55f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2f + 12f * (1f - local)),
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(gold.copy(alpha = 0.30f * (1f - p)), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.4f,
                ),
                radius = size.minDimension * 0.4f,
                center = center,
            )
        }
    }
}

/** Mutable trigger for [ManiacBurstHost]; call [fire] when a burst should happen. */
class ManiacBurstState {
    var token by mutableIntStateOf(0)
        private set

    fun fire() {
        token++
    }
}

/**
 * A radial burst of sparks — used when a track is liked or play/pause is tapped. Drawn on one
 * Canvas, only exists while the burst runs, and only ever in maniac mode.
 */
@Composable
fun ManiacBurstHost(
    state: ManiacBurstState,
    color: Color,
    enabled: Boolean = LocalManiacMode.current,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state.token) {
        if (state.token > 0) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(durationMillis = 720, easing = LinearOutSlowInEasing))
            progress.snapTo(0f)
        }
    }
    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p <= 0f || p >= 1f) return@Canvas
        val count = 18
        val base = size.minDimension * 0.34f
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * 2f * PI.toFloat() + 0.35f
            // Two rings of particles so the burst reads as depth, not a flat circle.
            val distance = base * (if (i % 2 == 0) 1.25f else 0.85f) * p
            val fade = (1f - p).coerceIn(0f, 1f)
            val radius = (size.minDimension * 0.012f) * (1f - p * 0.6f)
            drawCircle(
                color = color.copy(alpha = fade * 0.9f),
                radius = radius,
                center = Offset(
                    x = center.x + cos(angle) * distance,
                    y = center.y + sin(angle) * distance,
                ),
            )
            if (i % 3 == 0) {
                drawCircle(
                    color = color.copy(alpha = fade * 0.35f),
                    radius = radius * 2.4f,
                    center = Offset(
                        x = center.x + cos(angle) * distance * 0.7f,
                        y = center.y + sin(angle) * distance * 0.7f,
                    ),
                )
            }
        }
    }
}

/**
 * The same burst, but anchored to the middle of the window through a popup. That means any button
 * anywhere can throw one without the screen it lives on having to wrap itself in another Box.
 */
@Composable
fun ManiacBurstPopup(
    state: ManiacBurstState,
    color: Color,
    enabled: Boolean = LocalManiacMode.current,
) {
    if (!enabled) return
    var active by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(state.token) {
        if (state.token == 0) return@LaunchedEffect
        active = true
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 780, easing = LinearOutSlowInEasing))
        active = false
    }
    if (!active) return
    Popup(
        alignment = Alignment.Center,
        properties = PopupProperties(focusable = false, clippingEnabled = false),
    ) {
        Canvas(modifier = Modifier.size(300.dp)) {
            val p = progress.value
            val base = size.minDimension * 0.34f
            repeat(18) { i ->
                val angle = (i.toFloat() / 18f) * 2f * PI.toFloat() + 0.35f
                val distance = base * (if (i % 2 == 0) 1.3f else 0.85f) * p
                val fade = (1f - p).coerceIn(0f, 1f)
                drawCircle(
                    color = color.copy(alpha = fade * 0.85f),
                    radius = size.minDimension * 0.014f * (1f - p * 0.6f),
                    center = Offset(
                        x = center.x + cos(angle) * distance,
                        y = center.y + sin(angle) * distance,
                    ),
                )
            }
        }
    }
}

/**
 * Coverflow depth on a shelf row: the card at the middle of the viewport sits flat and full size,
 * cards toward either edge turn away on their Y axis, shrink slightly and dim. Everything is read
 * in the draw phase from the lazy list's own layout info, so scrolling never recomposes a card.
 */
@Composable
fun Modifier.maniacCoverflow(
    state: LazyListState,
    index: Int,
    enabled: Boolean = LocalManiacMode.current,
): Modifier {
    if (!enabled) return this
    return this
        .graphicsLayer {
            val layout = state.layoutInfo
            val info = layout.visibleItemsInfo.firstOrNull { it.index == index }
                ?: return@graphicsLayer
            val span = (layout.viewportEndOffset - layout.viewportStartOffset)
                .coerceAtLeast(1)
            val viewportCenter = (layout.viewportStartOffset + layout.viewportEndOffset) / 2f
            val itemCenter = info.offset + info.size / 2f
            val distance = ((itemCenter - viewportCenter) / (span / 2f)).coerceIn(-1f, 1f)
            val depth = abs(distance)
            val scale = 1f - depth * 0.10f
            scaleX = scale
            scaleY = scale
            rotationY = distance * 12f
            alpha = 1f - depth * 0.18f
            cameraDistance = 20f * density
        }
}

/**
 * A rotating rose-gold rim for the controls that change the sound: shuffle, like, presets. It is a
 * single stroke on a swept gradient, drawn behind the content, and only exists in maniac mode.
 */
@Composable
fun Modifier.maniacGlowBorder(
    cornerRadius: Dp = 18.dp,
    borderWidth: Dp = 1.6.dp,
    enabled: Boolean = LocalManiacMode.current,
): Modifier {
    if (!enabled) return this
    val transition = rememberInfiniteTransition(label = "maniac_border")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 2800, easing = LinearEasing)),
        label = "maniac_border_phase",
    )
    val gold = LocalHaloAccent.current
    return this.drawWithCache {
        val brush = Brush.sweepGradient(
            0.00f to gold.copy(alpha = 0.90f),
            0.30f to gold.copy(alpha = 0.08f),
            0.60f to gold,
            0.82f to gold.copy(alpha = 0.12f),
            1.00f to gold.copy(alpha = 0.90f),
            center = Offset(size.width / 2f, size.height / 2f),
        )
        val radius = CornerRadius(cornerRadius.toPx())
        val stroke = Stroke(width = borderWidth.toPx())
        onDrawBehind {
            rotate(degrees = phase * 360f, pivot = center) {
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset.Zero,
                    size = size,
                    cornerRadius = radius,
                    style = stroke,
                )
            }
        }
    }
}

