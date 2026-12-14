package com.maloy.muzza.ui.halo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The selectable chip used on pages: equalizer presets, widget backgrounds, recent searches.
 *
 * It is the same idea as the filter row that sits on the home photograph, but drawn for paper
 * instead of for an image. Instead of the stock Material chip — which brings its own 32dp height,
 * outline at 1dp and checked icon — it follows the active preset's chip style, so a page's chips
 * read like the rest of that preset: filled pills on Glass, hairline outlines on Immersive,
 * dotted micro-labels on Amoled, underlined words on Premium.
 */
@Composable
fun HaloChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val style = LocalHaloStyle.current
    val scheme = MaterialTheme.colorScheme
    val accent = haloAccentOnPage()
    val text = if (style.sectionTitleCaps) label.uppercase() else label
    val ink = scheme.onSurface.copy(alpha = if (enabled) 0.82f else 0.38f)

    when (style.chipStyle) {
        HaloChipStyle.SOLID -> Box(
            modifier = modifier
                .height(30.dp)
                .clip(CircleShape)
                .background(
                    if (selected) accent.copy(alpha = if (enabled) 1f else 0.4f)
                    else scheme.surfaceContainerHigh
                )
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChipText(
                text = text,
                color = if (selected) HaloInk else ink,
                size = 12.sp,
                spacing = 0.2.sp,
                weight = FontWeight.Medium,
            )
        }

        HaloChipStyle.OUTLINE -> Box(
            modifier = modifier
                .height(30.dp)
                .clip(CircleShape)
                .background(if (selected) accent.copy(alpha = 0.14f) else Color.Transparent)
                .border(
                    width = 0.75.dp,
                    color = if (selected) accent.copy(alpha = 0.8f)
                    else scheme.outlineVariant.copy(alpha = 0.8f),
                    shape = CircleShape,
                )
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChipText(
                text = text,
                color = if (selected) scheme.onSurface else ink,
                size = 12.sp,
                spacing = 0.4.sp,
                weight = FontWeight.Medium,
            )
        }

        HaloChipStyle.DOT -> Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 7.dp),
        ) {
            if (selected) {
                Box(
                    Modifier
                        .size(3.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(Modifier.width(5.dp))
            }
            ChipText(
                text = text.uppercase(),
                color = if (selected) scheme.onSurface else ink.copy(alpha = 0.6f),
                size = 10.sp,
                spacing = 1.1.sp,
                weight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            )
        }

        HaloChipStyle.QUIET -> Box(
            modifier = modifier
                .clickable(enabled = enabled, onClick = onClick)
                .padding(horizontal = 6.dp, vertical = 7.dp),
            contentAlignment = Alignment.Center,
        ) {
            ChipText(
                text = text,
                color = if (selected) scheme.onSurface else ink.copy(alpha = 0.62f),
                size = 11.sp,
                spacing = 0.8.sp,
                weight = if (selected) FontWeight.Medium else FontWeight.Normal,
                underline = selected,
            )
        }
    }
}

/**
 * One row of [HaloChip]s with the page's own spacing, so a chip list does not need a LazyRow per
 * screen just to get consistent gaps.
 */
@Composable
fun HaloChipRow(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun ChipText(
    text: String,
    color: Color,
    size: TextUnit,
    spacing: TextUnit,
    weight: FontWeight,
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
        textDecoration = if (underline) TextDecoration.Underline else null,
    )
}
