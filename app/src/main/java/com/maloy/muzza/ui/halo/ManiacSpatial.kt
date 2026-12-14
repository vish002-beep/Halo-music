package com.maloy.muzza.ui.halo

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 3D Spatial Player — the optional depth layer for the full-screen player.
 *
 * Off by default and independent of [LocalManiacMode]: with only this on, the player gets the
 * parallax depth and nothing else. Everything it draws is a `graphicsLayer` transform or a
 * `drawBehind` pass, so layers are re-rasterised, never re-laid-out, and the touch targets of the
 * controls move with their layer (Compose hit-tests through the layer transform), which keeps
 * every button exactly where it looks.
 */
val LocalSpatialPlayer = staticCompositionLocalOf { false }

/** Normalised lean in -1..1 on each axis, so every layer can scale the same motion. */
private fun ManiacTilt.leanX(): Float =
    (rotationX / maxDegrees.coerceAtLeast(1f)).coerceIn(-1f, 1f)

private fun ManiacTilt.leanY(): Float =
    (rotationY / maxDegrees.coerceAtLeast(1f)).coerceIn(-1f, 1f)

/**
 * Layer 1, the background: the aurora leans the other way, drifts sideways a little and is
 * scaled past the screen edges, so the parallax can never expose an empty border.
 */
fun Modifier.maniacSpatialBackdrop(tilt: ManiacTilt): Modifier = this.graphicsLayer {
    val leanX = tilt.leanX()
    val leanY = tilt.leanY()
    rotationX = -leanX * 4f
    rotationY = -leanY * 4f
    translationX = -leanY * 16.dp.toPx()
    translationY = -leanX * 12.dp.toPx()
    scaleX = 1.08f
    scaleY = 1.08f
    cameraDistance = 26f * density
}

/**
 * Layer 2, the midground: title, seek bar and transport. They tilt less than the artwork, drift
 * the same direction and carry a soft shadow that slides away from the light, so they read as
 * glass floating above the aurora while every control stays where the finger expects it.
 */
fun Modifier.maniacSpatialFloat(
    tilt: ManiacTilt,
    cornerRadius: Dp = 30.dp,
): Modifier = this
    .graphicsLayer {
        val leanX = tilt.leanX()
        val leanY = tilt.leanY()
        rotationX = leanX * 8f
        rotationY = leanY * 8f
        translationX = leanY * 18.dp.toPx()
        translationY = leanX * 10.dp.toPx()
        cameraDistance = 18f * density
    }
    .drawBehind {
        val leanX = tilt.leanX()
        val leanY = tilt.leanY()
        val radius = CornerRadius(cornerRadius.toPx())
        // The shadow falls opposite the lean: tilt right and it slides left.
        val dx = -leanY * 18.dp.toPx()
        val dy = -leanX * 14.dp.toPx() + 4.dp.toPx()
        repeat(3) { pass ->
            val spread = (pass + 1) * 5.dp.toPx()
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.055f),
                topLeft = Offset(dx - spread, dy - spread * 0.55f),
                size = Size(size.width + spread * 2f, size.height + spread * 1.3f),
                cornerRadius = CornerRadius(radius.x + spread),
            )
        }
        // Glass: a very light sheet with a sheen that follows the lean and a hairline rim.
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.075f + 0.03f * leanY),
                    Color.White.copy(alpha = 0.02f),
                    Color.Transparent,
                ),
                start = Offset(size.width * (0.5f + 0.5f * leanY), 0f),
                end = Offset(size.width * (0.35f + 0.5f * leanY), size.height),
            ),
            cornerRadius = radius,
            size = size,
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.085f),
            cornerRadius = radius,
            size = size,
            style = Stroke(width = 1.dp.toPx()),
        )
    }

/**
 * Layer 3, the hero: a shadow under the artwork that shifts opposite the tilt and grows as the
 * card leans further, so the cover pops off the controls instead of sitting flat on them.
 */
fun Modifier.maniacHeroShadow(
    tilt: ManiacTilt,
    cornerRadius: Dp,
): Modifier = this.drawBehind {
    val leanX = tilt.leanX()
    val leanY = tilt.leanY()
    val radius = CornerRadius(cornerRadius.toPx())
    val depth = (abs2(leanX) + abs2(leanY)).coerceIn(0f, 1.4f)
    val dx = -leanY * 26.dp.toPx()
    val dy = -leanX * 22.dp.toPx() + 10.dp.toPx()
    repeat(4) { pass ->
        val spread = (pass + 1) * (6.dp.toPx() + depth * 3.dp.toPx())
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.11f - pass * 0.02f + depth * 0.015f),
            topLeft = Offset(dx - spread, dy - spread * 0.55f),
            size = Size(size.width + spread * 2f, size.height + spread * 1.25f),
            cornerRadius = CornerRadius(radius.x + spread * 0.8f),
        )
    }
}

private fun abs2(value: Float): Float = if (value < 0f) -value else value
