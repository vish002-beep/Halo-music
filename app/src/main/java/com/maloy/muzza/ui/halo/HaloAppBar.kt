package com.maloy.muzza.ui.halo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * HALO's app bar.
 *
 * The stock bar painted an elevated Material strip with a centred, bold title, so every screen
 * opened on a band of chrome that belonged to another app. This one belongs to the page: the bar
 * is the page's own colour, the title is set at reading weight with a little tracking, and a single
 * padded hairline marks where the bar ends — the same rule the section titles use.
 *
 * A caller that passes a transparent container (Home, which floats its bar over the photograph)
 * gets no plate and no rule at all, so the picture stays uninterrupted.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(),
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    val scheme = MaterialTheme.colorScheme
    // Anything close to fully transparent is the caller saying "let what is behind me show".
    val floating = colors.containerColor.alpha < 0.05f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (floating) Color.Transparent else scheme.background)
    ) {
        CenterAlignedTopAppBar(
            title = {
                ProvideTextStyle(
                    MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.2.sp,
                    )
                ) {
                    title()
                }
            },
            navigationIcon = navigationIcon,
            actions = actions,
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = colors.titleContentColor,
                navigationIconContentColor = colors.navigationIconContentColor,
                actionIconContentColor = colors.actionIconContentColor,
            ),
            windowInsets = windowInsets,
            scrollBehavior = scrollBehavior,
        )

        if (!floating) {
            HorizontalDivider(
                thickness = 0.75.dp,
                color = scheme.outlineVariant.copy(alpha = 0.55f),
                modifier = Modifier.padding(horizontal = 20.dp),
            )
        }
    }
}
