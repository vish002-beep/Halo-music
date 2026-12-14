package com.maloy.muzza.ui.halo

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maloy.muzza.constants.HaloPreset

/** One destination in the bottom bar. */
data class HaloNavEntry(
    @DrawableRes val icon: Int,
    @DrawableRes val iconActive: Int,
    val label: String,
    val selected: Boolean,
    val onClick: () -> Unit,
)

/**
 * HALO's bottom navigation.
 *
 * It is deliberately not a Material NavigationBar: that one paints a full-width slab with a large
 * pill behind the active item, which on a full-bleed photo reads as a second, heavier surface
 * bolted under the image. This is a small floating capsule instead — 60dp tall, hairline edge, one
 * quiet rounded highlight behind the active icon — so the photograph and the feed stay the
 * loudest thing on the screen.
 */
@Composable
fun HaloNavBar(
    items: List<HaloNavEntry>,
    bottomInset: Dp,
    modifier: Modifier = Modifier,
    // Settings sits at the far right of the capsule, past a hairline: it is a destination, not
    // one of the three tabs, so it should not read as a fourth equal peer.
    trailing: HaloNavEntry? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // The bar is one of the glass elements: in the Glass preset it goes translucent with a white
    // hairline and a single diagonal sheen, so the wallpaper continues under it. The other presets
    // keep their own opaque surface, which is what makes them distinct.
    val glassSpec = rememberHaloGlassSpec()
    val glass = LocalHaloStyle.current.preset == HaloPreset.GLASS
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = bottomInset + 8.dp)
            .height(60.dp),
        shape = RoundedCornerShape(30.dp),
        color = if (glass) {
            // A little denser than a card: the labels have to stay readable over the feed.
            scheme.surfaceContainerHigh.copy(
                alpha = (0.56f + glassSpec.fill * 0.6f).coerceIn(0.5f, 0.92f)
            )
        } else {
            scheme.surfaceContainerHigh.copy(alpha = 0.94f)
        },
        contentColor = scheme.onSurface,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(
            1.dp,
            if (glass) {
                Color.White.copy(alpha = (glassSpec.edge + 0.10f).coerceAtMost(0.5f))
            } else {
                scheme.outlineVariant.copy(alpha = 0.55f)
            }
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (glass) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.04f),
                                )
                            )
                        )
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                items.forEach { entry ->
                    HaloNavButton(
                        entry = entry,
                        modifier = Modifier.weight(1f),
                    )
                }

                trailing?.let { entry ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .width(1.dp)
                            .height(24.dp)
                            .background(scheme.outlineVariant.copy(alpha = 0.6f))
                    )
                    HaloNavButton(
                        entry = entry,
                        modifier = Modifier.weight(0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HaloNavButton(
    entry: HaloNavEntry,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val contentColor by animateColorAsState(
        targetValue = if (entry.selected) scheme.primary else scheme.onSurfaceVariant,
        animationSpec = tween(220),
        label = "navTint",
    )
    val highlight by animateFloatAsState(
        targetValue = if (entry.selected) 1f else 0f,
        animationSpec = tween(220),
        label = "navHighlight",
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(24.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = entry.onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(width = 40.dp, height = 26.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (highlight > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            scheme.primary.copy(alpha = 0.16f * highlight),
                            RoundedCornerShape(13.dp),
                        )
                )
            }
            Icon(
                painter = painterResource(
                    if (entry.selected) entry.iconActive else entry.icon
                ),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            text = entry.label,
            color = contentColor,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            fontWeight = if (entry.selected) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 0.2.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}
