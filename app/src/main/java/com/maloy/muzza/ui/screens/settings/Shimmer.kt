package com.maloy.muzza.ui.screens.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

/**
 * The slow sheen used over the app mark on the settings header and the setup wizard.
 *
 * It is a draw modifier, not a brush handed out by composition: the sweep value is read inside the
 * draw lambda, so the sheen repaints without recomposing the page behind it. Returning a fresh
 * [Brush] from a composable meant the whole settings screen — every group, row and switch — was
 * recomposed sixty times a second for as long as it was on screen, to move one highlight.
 */
@Composable
fun Modifier.haloShimmerSheen(): Modifier {
    val colors = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
    )

    val transition = rememberInfiniteTransition(label = "shimmer")
    val shift = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "shimmer_shift",
    )

    return drawBehind {
        val travelled = shift.value
        drawRect(
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset.Zero,
                end = Offset(x = travelled, y = travelled),
            )
        )
    }
}
