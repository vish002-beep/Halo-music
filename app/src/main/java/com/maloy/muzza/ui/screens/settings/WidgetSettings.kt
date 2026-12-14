package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import com.maloy.muzza.ui.halo.HaloChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.MusicWidget
import com.maloy.muzza.R
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.component.SwitchPreference
import com.maloy.muzza.utils.rememberPreference

/**
 * The home-screen widget's look. Changing anything here refreshes every placed widget right away
 * instead of waiting for the next track change.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = androidx.compose.ui.platform.LocalContext.current

    val (background, onBackgroundChange) = rememberPreference(HaloExtra.WidgetBackgroundKey, "dark")
    val (accent, onAccentChange) = rememberPreference(HaloExtra.WidgetAccentKey, "white")
    val (minimal, onMinimalChange) = rememberPreference(HaloExtra.WidgetMinimalKey, false)
    val (progress, onProgressChange) = rememberPreference(HaloExtra.WidgetProgressKey, true)

    fun refresh() = MusicWidget.updateAllWidgets(context)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState()),
        ) {
            Spacer(
                Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)
                )
            )

            PreferenceGroupTitle(title = stringResource(R.string.widget_settings))

            PreferenceGroupTitle(title = stringResource(R.string.widget_background))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    listOf("dark", "light", "rose", "transparent")
                ) { value ->
                    HaloChip(
                        label = value.replaceFirstChar { it.uppercase() },
                        selected = background == value,
                        onClick = {
                            onBackgroundChange(value)
                            refresh()
                        },
                    )
                }
            }

            PreferenceGroupTitle(title = stringResource(R.string.widget_accent))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    listOf("white", "rose", "gold", "mint", "sky")
                ) { value ->
                    HaloChip(
                        label = value.replaceFirstChar { it.uppercase() },
                        selected = accent == value,
                        onClick = {
                            onAccentChange(value)
                            refresh()
                        },
                    )
                }
            }

            SwitchPreference(
                title = { Text(stringResource(R.string.widget_minimal)) },
                checked = minimal,
                onCheckedChange = {
                    onMinimalChange(it)
                    refresh()
                },
            )
            SwitchPreference(
                title = { Text(stringResource(R.string.widget_progress)) },
                checked = progress,
                onCheckedChange = {
                    onProgressChange(it)
                    refresh()
                },
            )

            Text(
                text = "Place the widget from your launcher's widget picker.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(24.dp))
        }

        HaloTopAppBar(
            title = { Text(stringResource(R.string.widget_settings), fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }
}
