package com.maloy.muzza.ui.halo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * HALO's transport control: a hairline disc, not a filled Material button.
 *
 * The stock player used tinted `FilledTonalIconButton`s, so shuffle and repeat read as grey chips
 * floating on the artwork. Here the button is its own outline — thin while off, drawing itself in
 * when on — and only play/pause is ever a solid disc, because it is the one control that has to be
 * findable without being looked at.
 */
@Composable
fun HaloTransportButton(
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    filled: Boolean = false,
    /** Ink used for the glyph when the disc is filled. */
    fillInk: Color = HaloInk,
    size: Dp = 38.dp,
    content: @Composable () -> Unit,
) {
    val outlined = !filled
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                when {
                    filled -> if (enabled) tint else tint.copy(alpha = 0.38f)
                    active -> tint.copy(alpha = 0.14f)
                    else -> Color.Transparent
                }
            )
            .then(
                if (outlined) {
                    Modifier.border(
                        width = if (active) 0.9.dp else 0.7.dp,
                        color = tint.copy(
                            alpha = when {
                                !enabled -> 0.14f
                                active -> 0.85f
                                else -> 0.30f
                            }
                        ),
                        shape = CircleShape,
                    )
                } else {
                    Modifier
                }
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val ink = when {
            !enabled -> tint.copy(alpha = 0.38f)
            filled -> fillInk
            else -> tint
        }
        CompositionLocalProvider(LocalContentColor provides ink) {
            content()
        }
    }
}
