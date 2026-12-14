package com.maloy.muzza.ui.component

import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.ui.halo.HaloGlassSpec
import com.maloy.muzza.ui.halo.haloGlass


import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.maloy.muzza.ui.halo.maniacPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maloy.muzza.ui.halo.HaloChipStyle
import com.maloy.muzza.ui.halo.LocalHaloStyle

/**
 * The filter chips that sit on the home photograph.
 *
 * These are deliberately much smaller than a stock FilterChip: 28dp tall with a 12sp label, so the
 * row reads as a caption on the wallpaper instead of a second toolbar eating the photograph. The
 * four design presets draw them differently (filled, outlined, dotted, plain text) because the chip
 * is the element that sits closest to the image.
 */
@Composable
fun <E> ChipsRow(
    chips: List<Pair<E, String>>,
    currentValue: E,
    onValueUpdate: (E) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val style = LocalHaloStyle.current
    val onImage = Color.White

    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(style.gutter))

        chips.forEach { (value, label) ->
            val selected = currentValue == value
            val text = if (style.sectionTitleCaps) label.uppercase() else label

            when (style.chipStyle) {
                HaloChipStyle.SOLID -> Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(CircleShape)
                        .then(
                            // On the Glass preset the unselected chips are the same frosted
                            // material as the cards, so the filter row belongs to the glass too.
                            if (style.preset == HaloPreset.GLASS && !selected) {
                                Modifier.haloGlass(
                                    HaloGlassSpec(corner = 14f),
                                    shape = CircleShape,
                                )
                            } else {
                                Modifier.background(
                                    if (selected) onImage.copy(alpha = 0.92f)
                                    else containerColor
                                )
                            }
                        )
                        .maniacPress(depth = 0.90f)
                        .clickable { onValueUpdate(value) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ChipLabel(
                        text = text,
                        color = if (selected) Color.Black.copy(alpha = 0.85f)
                        else onImage.copy(alpha = 0.9f),
                        spacing = 0.2.sp,
                    )
                }

                HaloChipStyle.OUTLINE -> Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(CircleShape)
                        .background(if (selected) onImage.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            width = 1.dp,
                            color = onImage.copy(alpha = if (selected) 0.75f else 0.32f),
                            shape = CircleShape,
                        )
                        .maniacPress(depth = 0.90f)
                        .clickable { onValueUpdate(value) }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ChipLabel(
                        text = text,
                        color = onImage.copy(alpha = if (selected) 1f else 0.66f),
                        spacing = 0.4.sp,
                    )
                }

                HaloChipStyle.DOT -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .maniacPress(depth = 0.90f)
                        .clickable { onValueUpdate(value) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    if (selected) {
                        Box(
                            Modifier
                                .size(3.dp)
                                .clip(CircleShape)
                                .background(onImage)
                        )
                        Spacer(Modifier.width(5.dp))
                    }
                    ChipLabel(
                        text = text,
                        color = onImage.copy(alpha = if (selected) 1f else 0.5f),
                        spacing = 1.1.sp,
                        weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        size = 10.sp,
                    )
                }

                HaloChipStyle.QUIET -> Box(
                    modifier = Modifier
                        .maniacPress(depth = 0.90f)
                        .clickable { onValueUpdate(value) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    ChipLabel(
                        text = text,
                        color = onImage.copy(alpha = if (selected) 1f else 0.5f),
                        spacing = 0.8.sp,
                        weight = if (selected) FontWeight.Medium else FontWeight.Normal,
                        underline = selected,
                    )
                }
            }

            Spacer(Modifier.width(if (style.chipStyle == HaloChipStyle.DOT) 4.dp else 6.dp))
        }
    }
}

@Composable
private fun ChipLabel(
    text: String,
    color: Color,
    spacing: androidx.compose.ui.unit.TextUnit,
    weight: FontWeight = FontWeight.Medium,
    size: androidx.compose.ui.unit.TextUnit = 12.sp,
    underline: Boolean = false,
) {
    Text(
        text = text,
        color = color,
        fontSize = size,
        lineHeight = size,
        fontWeight = weight,
        letterSpacing = spacing,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium.copy(
            fontSize = size,
            letterSpacing = spacing,
            fontWeight = weight,
        ),
        textDecoration = if (underline) {
            androidx.compose.ui.text.style.TextDecoration.Underline
        } else {
            null
        },
    )
}
