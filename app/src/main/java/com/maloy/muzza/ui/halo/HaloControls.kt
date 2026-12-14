package com.maloy.muzza.ui.halo

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * The plate every settings row and panel sits on.
 *
 * The stock screen put one Material card around every single row, so the page read as a stack of
 * unrelated boxes. HALO uses one quiet plate per row — same radius, same fill, 3dp apart — which
 * groups rows by proximity instead of by border, and lets the group label do the sectioning.
 */
/**
 * The accent as it should actually be drawn on the page.
 *
 * The default accent is off-white, and the app follows the system theme, so on a light page an
 * off-white control would be a control nobody can see. When the chosen accent sits too close to
 * the page behind it, the control uses ink instead — the colour is still the listener's, it is
 * just allowed to be legible.
 */
@Composable
internal fun haloAccentOnPage(): Color {
    val accent = LocalHaloAccent.current
    val background = MaterialTheme.colorScheme.background
    return if (abs(accent.luminance() - background.luminance()) < 0.25f) {
        MaterialTheme.colorScheme.onSurface
    } else {
        accent
    }
}

@Composable
fun Modifier.haloPlate(radius: Dp = 18.dp): Modifier =
    this
        .clip(RoundedCornerShape(radius))
        .background(MaterialTheme.colorScheme.surfaceContainerLow)

/**
 * HALO's switch: a hairline track that fills with the accent, and a ink thumb that travels across
 * it. No check or cross glyph — the position of the thumb is the state, which is how a physical
 * toggle reads.
 */
@Composable
fun HaloSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val accent = haloAccentOnPage()
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    val track by animateColorAsState(
        targetValue = if (checked) accent else scheme.outlineVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "halo_switch_track",
    )
    val thumb by animateDpAsState(
        targetValue = if (checked) 18.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.8f),
        label = "halo_switch_thumb",
    )

    Box(
        modifier = modifier
            .size(width = 44.dp, height = 26.dp)
            .clip(CircleShape)
            .background(if (enabled) track else track.copy(alpha = 0.45f))
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                interactionSource = interaction,
                indication = null,
                onValueChange = onCheckedChange,
            )
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumb)
                .size(20.dp)
                .clip(CircleShape)
                .background(if (checked) HaloInk else scheme.surface)
                .border(
                    width = 0.75.dp,
                    color = if (checked) Color.Transparent else scheme.outline.copy(alpha = 0.6f),
                    shape = CircleShape,
                ),
        )
    }
}

/**
 * HALO's slider: the same Material slider mechanics, restyled so the part that is set is the
 * accent and the part that is not is a hairline. Drawn with the theme's own gesture handling, so
 * the interaction and accessibility of the control are unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val accent = haloAccentOnPage()
    val scheme = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }

    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        interactionSource = interaction,
        colors = SliderDefaults.colors(
            thumbColor = accent,
            activeTrackColor = accent,
            inactiveTrackColor = scheme.outlineVariant,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
        thumb = {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(accent)
                    .border(
                        width = 3.dp,
                        color = scheme.surface.copy(alpha = 0.45f),
                        shape = CircleShape,
                    ),
            )
        },
    )
}

/**
 * The music progress slider.
 *
 * A 2dp rule, the listened part in the accent, and a small dot for the playhead — nothing else. No
 * track well, no thumb ring, no tick marks: a timeline should read as a line drawn across the page,
 * not as a control panel. It is the default slider style, and the same drawing is used for every
 * other slider in the app so the player, the sleep timer and the settings panels agree.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloProgressSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        valueRange = valueRange,
        steps = steps,
        onValueChangeFinished = onValueChangeFinished,
        colors = SliderDefaults.colors(
            thumbColor = Color.Transparent,
            activeTrackColor = Color.Transparent,
            inactiveTrackColor = Color.Transparent,
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
        // The thumb is drawn by the track instead: an empty slot keeps the Material drag target
        // and accessibility semantics while the line stays uninterrupted.
        thumb = { Spacer(Modifier.size(0.dp)) },
        track = { state ->
            HaloProgressTrack(
                sliderState = state,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloProgressTrack(
    sliderState: SliderState,
    modifier: Modifier = Modifier,
    accent: Color = LocalHaloAccent.current,
    inactive: Color = MaterialTheme.colorScheme.outlineVariant,
    trackHeight: Dp = 2.dp,
) {
    // A caller-supplied accent close to the page is resolved the same way the controls above do.
    val ink = if (abs(accent.luminance() - MaterialTheme.colorScheme.background.luminance()) < 0.25f) {
        MaterialTheme.colorScheme.onSurface
    } else {
        accent
    }
    val start = sliderState.valueRange.start
    val end = sliderState.valueRange.endInclusive
    val fraction = if (end - start == 0f) {
        0f
    } else {
        ((sliderState.value - start) / (end - start)).coerceIn(0f, 1f)
    }

    Canvas(
        modifier = modifier.height(20.dp)
    ) {
        val stroke = trackHeight.toPx()
        val y = center.y
        val corner = CornerRadius(stroke / 2, stroke / 2)

        drawRoundRect(
            color = inactive.copy(alpha = 0.55f),
            topLeft = Offset(0f, y - stroke / 2),
            size = Size(size.width, stroke),
            cornerRadius = corner,
        )

        val played = size.width * fraction
        if (played > 0f) {
            drawRoundRect(
                color = ink,
                topLeft = Offset(0f, y - stroke / 2),
                size = Size(played, stroke),
                cornerRadius = corner,
            )
        }

        drawCircle(
            color = ink,
            radius = 4.dp.toPx(),
            center = Offset(played, y),
        )
    }
}
