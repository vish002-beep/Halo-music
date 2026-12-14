package com.maloy.muzza.ui.halo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maloy.muzza.constants.HaloGlassCardBorderKey
import com.maloy.muzza.constants.HaloGlassCardCornerKey
import com.maloy.muzza.constants.HaloGlassCardFillKey
import com.maloy.muzza.utils.rememberPreference

/**
 * The numbers behind every frosted surface in the Glass preset. They are the listener's: the
 * "Cards" editor on Home writes them, and every glass element reads them back, so one set
 * of sliders tunes the cards, the shelves and the navigation together.
 */
data class HaloGlassSpec(
    val fill: Float = 0.18f,
    val corner: Float = 22f,
    val edge: Float = 0.22f,
) {
    val shape: RoundedCornerShape get() = RoundedCornerShape(corner.dp)
}

/**
 * How a shelf or a cover is surfaced. The shelves ask for one of these instead of each of them
 * deciding for itself, so turning the Premium panels off removes every one of them at once.
 */
enum class HaloCardStyle {
    /** No chrome: the covers sit straight on the page. */
    PLAIN,

    /** Frosted, translucent, sitting on the wallpaper. */
    GLASS,

    /** Warm editorial panel: a quiet tint, a hairline rule and a top-lit sheen. */
    PREMIUM,
}

/**
 * The spec in force for the whole app. It is provided once (see HALO's theme) so an element deep
 * in a list can be glass with a single modifier instead of every row reading three preferences.
 */
val LocalHaloGlassSpec = staticCompositionLocalOf { HaloGlassSpec() }

@Composable
fun rememberHaloGlassSpec(): HaloGlassSpec {
    val (fill) = rememberPreference(HaloGlassCardFillKey, 0.18f)
    val (corner) = rememberPreference(HaloGlassCardCornerKey, 22f)
    val (edge) = rememberPreference(HaloGlassCardBorderKey, 0.22f)
    return remember(fill, corner, edge) {
        HaloGlassSpec(
            fill = fill.coerceIn(0f, 0.6f),
            corner = corner.coerceIn(4f, 40f),
            edge = edge.coerceIn(0f, 0.6f),
        )
    }
}

/**
 * Translucent fill, hairline edge and a single diagonal sheen. There is deliberately no real
 * render blur: a live background blur is re-drawn every scrolled frame and is exactly what makes
 * a feed feel jerky on a mid-range phone, while the sheen reads as glass for free.
 */
@Composable
fun Modifier.haloGlass(
    spec: HaloGlassSpec = LocalHaloGlassSpec.current,
    shape: Shape = spec.shape,
    fillBoost: Float = 0f,
): Modifier {
    val fill = MaterialTheme.colorScheme.surfaceContainerHigh
        .copy(alpha = (spec.fill + fillBoost).coerceIn(0f, 0.85f))
    val sheen = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.16f),
                Color.Transparent,
                Color.White.copy(alpha = 0.05f),
            )
        )
    }
    return this
        .clip(shape)
        .background(fill, shape)
        .background(sheen, shape)
        .border(1.dp, Color.White.copy(alpha = spec.edge), shape)
}

/**
 * The Premium preset's panel, and the one surface that is deliberately nothing like glass.
 *
 * A glass card is translucent, round and ringed. A Premium card is printed stock: an opaque warm
 * sheet with fixed 14dp corners, an accent spine down its left edge and a hairline rule across the
 * top. No wallpaper reads through it, there is no white ring and no sheen, so a shelf of them is a
 * stack of printed cards rather than a pane of frosted glass — and, being two solid fills and two
 * draw calls, it is also cheaper per frame than the glass one.
 */
@Composable
fun Modifier.haloPremiumPanel(
    shape: Shape = HaloPremiumShape,
    tint: Float = 0.10f,
): Modifier {
    val scheme = MaterialTheme.colorScheme
    val accent = scheme.primary
    val strength = tint.coerceIn(0f, 0.30f)
    // Two layers, both opaque enough that whatever is behind never shows through: the preset's
    // own sheet colour, then a wash of the accent so the panel belongs to the preset's palette.
    val fill = scheme.surfaceContainerHigh
    val wash = accent.copy(alpha = 0.05f + strength * 0.30f)
    return this
        .clip(shape)
        .background(fill, shape)
        .background(wash, shape)
        .drawBehind {
            val spine = 3.dp.toPx()
            val inset = 12.dp.toPx()
            drawRect(
                color = accent.copy(alpha = 0.70f),
                topLeft = Offset(0f, inset),
                size = Size(spine, (size.height - inset * 2f).coerceAtLeast(0f)),
            )
            drawLine(
                color = accent.copy(alpha = 0.22f),
                start = Offset(inset, 0.5f),
                end = Offset(size.width - inset, 0.5f),
                strokeWidth = 1f,
            )
        }
}

/** Premium cards keep their own corners; the glass corner slider does not touch them. */
val HaloPremiumShape: RoundedCornerShape = RoundedCornerShape(14.dp)

/** One entry point for both carded looks, so a shelf only has to know which style it wants. */
@Composable
fun Modifier.haloCard(
    style: HaloCardStyle,
    spec: HaloGlassSpec = LocalHaloGlassSpec.current,
    premiumTint: Float = 0.10f,
    shape: Shape = spec.shape,
): Modifier = when (style) {
    HaloCardStyle.PLAIN -> this
    HaloCardStyle.GLASS -> haloGlass(spec, shape)
    HaloCardStyle.PREMIUM -> haloPremiumPanel(HaloPremiumShape, premiumTint)
}

/**
 * Turns a shelf's own scroll container into a carded one without a wrapper: the margin lives
 * outside the card, the card's padding lives inside it, and the edges are clipped so covers
 * glide in and out of the panel instead of being cut by an invisible box.
 */
@Composable
fun Modifier.haloShelfSurface(
    style: HaloCardStyle,
    spec: HaloGlassSpec,
    premiumTint: Float,
    gutter: Dp,
): Modifier = if (style == HaloCardStyle.PLAIN) {
    this
} else {
    this
        .padding(horizontal = gutter)
        .haloCard(style, spec, premiumTint)
        .padding(vertical = 8.dp)
}

/**
 * A shelf sitting on a card instead of floating over the wallpaper. The posts inside keep their own
 * scroll, so the tray only supplies the frame, the edge and the sheen.
 */
@Composable
fun HaloGlassTray(
    spec: HaloGlassSpec,
    modifier: Modifier = Modifier,
    style: HaloCardStyle = HaloCardStyle.GLASS,
    premiumTint: Float = 0.10f,
    content: @Composable () -> Unit,
) {
    if (style == HaloCardStyle.PLAIN) {
        content()
        return
    }
    Box(
        modifier = modifier
            .haloCard(style, spec, premiumTint)
            .padding(vertical = 8.dp),
    ) {
        content()
    }
}
