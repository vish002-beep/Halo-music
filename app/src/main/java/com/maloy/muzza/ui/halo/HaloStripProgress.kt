package com.maloy.muzza.ui.halo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The progress rule under the mini player.
 *
 * It was a Material progress bar: a 3dp band pinned to both edges of the screen, which read as a
 * system-level bar rather than part of the strip. This is a 2dp rounded rule inset from the edges,
 * so the strip ends the same way the plates and chips do.
 *
 * Position and duration are lambdas read inside the draw scope: playback ticks repaint this rule
 * only instead of recomposing the strip and everything behind it.
 */
@Composable
fun HaloStripProgress(
    position: () -> Long,
    duration: () -> Long,
    modifier: Modifier = Modifier,
    thickness: Dp = 2.dp,
    accent: Color = haloAccentOnPage(),
    track: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
    ) {
        val stroke = size.height
        val corner = CornerRadius(stroke / 2f, stroke / 2f)

        drawRoundRect(
            color = track,
            topLeft = Offset(0f, 0f),
            size = Size(size.width, stroke),
            cornerRadius = corner,
        )

        val total = duration().coerceAtLeast(1L)
        val fraction = (position().toFloat() / total).coerceIn(0f, 1f)
        if (fraction > 0f) {
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, 0f),
                size = Size((size.width * fraction).coerceAtLeast(stroke), stroke),
                cornerRadius = corner,
            )
        }
    }
}
