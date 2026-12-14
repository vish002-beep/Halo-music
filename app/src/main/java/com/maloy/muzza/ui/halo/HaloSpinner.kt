package com.maloy.muzza.ui.halo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * HALO's waiting state: one hairline arc turning on the spot.
 *
 * The stock control is a Material ring with a track behind it, which reads as a dial. A single
 * stroke of the accent reads as a line being drawn, which is what the rest of the app is made of.
 * It takes the same `modifier` / `color` / `strokeWidth` arguments as the Material spinner, so a
 * call site keeps its own size and colour.
 */
@Composable
fun HaloSpinner(
    modifier: Modifier = Modifier,
    color: Color = haloAccentOnPage(),
    strokeWidth: Dp = 1.6.dp,
) {
    val transition = rememberInfiniteTransition(label = "halo_spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(1000, easing = LinearEasing)),
        label = "halo_spinner_angle",
    )

    // The caller's modifier decides the size; the default only applies when it does not.
    Canvas(modifier = modifier.size(20.dp)) {
        val stroke = strokeWidth.toPx().coerceAtMost(size.minDimension / 3.2f)
        val inset = stroke / 2f
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 108f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}
