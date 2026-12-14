package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import com.maloy.muzza.ui.halo.HaloSlider
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.capitalize
import androidx.compose.ui.text.toLowerCase
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.R
import com.maloy.muzza.constants.EnableKugouKey
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.constants.EnableLrcLibKey
import com.maloy.muzza.constants.EnableSimpMusicKey
import com.maloy.muzza.constants.ListItemHeight
import com.maloy.muzza.constants.LyricFontSizeKey
import com.maloy.muzza.constants.LyricTrimKey
import com.maloy.muzza.constants.LyricsGlowKey
import com.maloy.muzza.constants.LyricsTint
import com.maloy.muzza.constants.LyricsTintKey
import com.maloy.muzza.constants.LyricsPosition
import com.maloy.muzza.constants.LyricsTextPositionKey
import com.maloy.muzza.constants.MultilineLrcKey
import com.maloy.muzza.constants.PreferredLyricsProvider
import com.maloy.muzza.constants.PreferredLyricsProviderKey
import com.maloy.muzza.ui.component.CounterDialog
import com.maloy.muzza.ui.component.EnumListPreference
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.component.ListDialog
import com.maloy.muzza.ui.component.ListPreference
import com.maloy.muzza.ui.component.PreferenceEntry
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.component.SwitchPreference
import com.maloy.muzza.ui.utils.backToMain
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsSettings(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (enableKugou, onEnableKugouChange) = rememberPreference(key = EnableKugouKey, defaultValue = true)
    val (lyricsPosition, onLyricsPositionChange) = rememberEnumPreference(LyricsTextPositionKey, defaultValue = LyricsPosition.CENTER)
    val (enableSimpMusic, onEnableSimpMusicChange) = rememberPreference(key = EnableSimpMusicKey, defaultValue = true)
    val (enableLrcLib, onEnableLrcLibChange) = rememberPreference(key = EnableLrcLibKey, defaultValue = true)
    val (preferredProvider, onPreferredProviderChange) = rememberEnumPreference(key = PreferredLyricsProviderKey, defaultValue = PreferredLyricsProvider.LRCLIB)
    val (multilineLrc, onMultilineLrcChange) = rememberPreference(MultilineLrcKey, defaultValue = true)
    val (lyricTrim, onLyricTrimChange) = rememberPreference(LyricTrimKey, defaultValue = false)
    val (lyricFontSize, onLyricFontSizeChange) = rememberPreference(LyricFontSizeKey, defaultValue = 20)
    val (lyricTint, onLyricTintChange) = rememberEnumPreference(LyricsTintKey, defaultValue = LyricsTint.WHITE)
    val (lyricGlow, onLyricGlowChange) = rememberPreference(LyricsGlowKey, defaultValue = true)
    val (lyricsOffset, onLyricsOffsetChange) = rememberPreference(HaloExtra.LyricsOffsetKey, 0)
    val (lyricsAnimation, onLyricsAnimationChange) =
        rememberPreference(HaloExtra.LyricsAnimationKey, true)
    var showOffsetDialog by remember { mutableStateOf(false) }

    var showFontSizeDialog by remember {
        mutableStateOf(false)
    }
    if (showFontSizeDialog) {
        CounterDialog(
            title = stringResource(R.string.lyrics_font_size),
            icon = { Icon(Icons.Rounded.FormatSize,null) },
            initialValue = lyricFontSize,
            upperBound = 28,
            lowerBound = 10,
            resetValue = 20,
            unitDisplay = " sp",
            onDismiss = { showFontSizeDialog = false },
            onConfirm = {
                onLyricFontSizeChange(it)
                showFontSizeDialog = false
            },
            onCancel = { showFontSizeDialog = false },
            onReset = { onLyricFontSizeChange(20) },
        )
    }

    var lyricsEnablerPreferenceDialog by remember {
        mutableStateOf(false)
    }

    if (lyricsEnablerPreferenceDialog) {
        ListDialog(
            onDismiss = { lyricsEnablerPreferenceDialog = false }
        ) {
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SwitchPreference(
                            title = { Text("SimpMusic")},
                            icon = { Icon(painterResource(R.drawable.lyrics),null) },
                            checked = enableSimpMusic,
                            onCheckedChange = onEnableSimpMusicChange
                        )
                    }
                }
            }
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SwitchPreference(
                            title = { Text("KuGou") },
                            icon = { Icon(painterResource(R.drawable.lyrics), null) },
                            checked = enableKugou,
                            onCheckedChange = onEnableKugouChange
                        )
                    }
                }
            }
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SwitchPreference(
                            title = { Text("LrcLib") },
                            icon = { Icon(painterResource(R.drawable.lyrics), null) },
                            checked = enableLrcLib,
                            onCheckedChange = onEnableLrcLibChange
                        )
                    }
                }
            }
        }
    }
    if (showOffsetDialog) {
        var tempOffset by remember { mutableStateOf(lyricsOffset) }
        AlertDialog(
            onDismissRequest = { showOffsetDialog = false },
            title = { Text(stringResource(R.string.lyrics_offset)) },
            text = {
                Column {
                    Text(
                        text = (if (tempOffset > 0) "+" else "") + tempOffset + " ms",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    HaloSlider(
                        value = tempOffset.toFloat(),
                        onValueChange = { tempOffset = (it / 50f).toInt() * 50 },
                        valueRange = -2000f..2000f,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onLyricsOffsetChange(tempOffset)
                        showOffsetDialog = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showOffsetDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
    ) {
        PreferenceGroupTitle(
            title = stringResource(R.string.main)
        )

        PreferenceEntry(
            title = { Text(stringResource(R.string.lyrics_providers)) },
            icon = { Icon(painterResource(R.drawable.lyrics), null) },
            onClick = { lyricsEnablerPreferenceDialog = true }
        )
        SwitchPreference(
            title = { Text(stringResource(R.string.lyrics_multiline_title)) },
            description = stringResource(R.string.lyrics_multiline_description),
            icon = { Icon(Icons.AutoMirrored.Rounded.Sort, null) },
            checked = multilineLrc,
            onCheckedChange = onMultilineLrcChange
        )
        SwitchPreference(
            title = { Text(stringResource(R.string.lyrics_trim_title)) },
            icon = { Icon(Icons.Rounded.ContentCut, null) },
            checked = lyricTrim,
            onCheckedChange = onLyricTrimChange
        )

        EnumListPreference(
            title = { Text(stringResource(R.string.lyrics_text_position)) },
            icon = { Icon(painterResource(R.drawable.lyrics), null) },
            selectedValue = lyricsPosition,
            onValueSelected = onLyricsPositionChange,
            valueText = {
                when (it) {
                    LyricsPosition.LEFT -> stringResource(R.string.left)
                    LyricsPosition.CENTER -> stringResource(R.string.center)
                    LyricsPosition.RIGHT -> stringResource(R.string.right)
                }
            }
        )
        PreferenceEntry(
            title = { Text( stringResource(R.string.lyrics_font_size)) },
            description = "$lyricFontSize sp",
            icon = { Icon(Icons.Rounded.FormatSize, null) },
            onClick = { showFontSizeDialog = true }
        )

        PreferenceGroupTitle(
            title = "Lyric colour"
        )
        LyricsColourRow(
            selected = lyricTint,
            onSelect = onLyricTintChange,
        )
        SwitchPreference(
            title = { Text("Glow on the current line") },
            description = "A soft halo of the lyric colour behind the line that is playing.",
            icon = { Icon(painterResource(R.drawable.lyrics), null) },
            checked = lyricGlow,
            onCheckedChange = onLyricGlowChange
        )
        SwitchPreference(
            title = { Text(stringResource(R.string.lyrics_animation)) },
            description = "The line being sung lifts and the others settle back.",
            icon = { Icon(painterResource(R.drawable.lyrics), null) },
            checked = lyricsAnimation,
            onCheckedChange = onLyricsAnimationChange
        )
        PreferenceEntry(
            title = { Text(stringResource(R.string.lyrics_offset)) },
            description = stringResource(R.string.lyrics_offset_hint) +
                " (" + (if (lyricsOffset > 0) "+" else "") + lyricsOffset + " ms)",
            icon = { Icon(painterResource(R.drawable.equalizer), null) },
            onClick = { showOffsetDialog = true }
        )

        PreferenceGroupTitle(
            title = stringResource(R.string.misc)
        )

        ListPreference(
            title = { Text(stringResource(R.string.default_lyrics_provider)) },
            icon = { Icon(painterResource(R.drawable.lyrics), null) },
            selectedValue = preferredProvider,
            values = listOf(PreferredLyricsProvider.KUGOU, PreferredLyricsProvider.LRCLIB, PreferredLyricsProvider.SIMPMUSIC),
            valueText = {
                it.name.toLowerCase(androidx.compose.ui.text.intl.Locale.current)
                    .capitalize(androidx.compose.ui.text.intl.Locale.current)
            },
            onValueSelected = onPreferredProviderChange
        )
    }
    HaloTopAppBar(
        title = { Text(stringResource(R.string.lyrics_settings_title)) },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = null
                )
            }
        },
        scrollBehavior = scrollBehavior
    )
}

/**
 * The lyric palette. Each dot is a colour the sheet can paint in; the ringed one is the colour in
 * use. The last dot follows the theme's accent instead of a fixed hue.
 */
@Composable
private fun LyricsColourRow(
    selected: LyricsTint,
    onSelect: (LyricsTint) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LyricsTint.values().forEach { tint ->
            val colour = tint.color ?: MaterialTheme.colorScheme.primary
            val active = tint == selected
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colour.copy(alpha = if (active) 1f else 0.55f))
                    .border(
                        width = if (active) 2.dp else 1.dp,
                        color = if (active) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        },
                        shape = CircleShape,
                    )
                    .clickable { onSelect(tint) },
            )
        }
    }
}