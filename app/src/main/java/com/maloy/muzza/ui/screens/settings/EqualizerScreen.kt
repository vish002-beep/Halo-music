package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import com.maloy.muzza.ui.halo.HaloChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import com.maloy.muzza.ui.halo.HaloSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.playback.HaloEqualizer
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.halo.maniacGlowBorder
import com.maloy.muzza.ui.halo.maniacPress
import com.maloy.muzza.ui.component.SwitchPreference
import com.maloy.muzza.utils.rememberPreference

/**
 * Five bands, the device's own presets and a bass shelf, driving [HaloEqualizer] live so the
 * change is audible while the slider is still moving.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val playerConnection = LocalPlayerConnection.current

    val (enabled, onEnabledChange) = rememberPreference(HaloExtra.EqualizerEnabledKey, false)
    val (presetRaw, onPresetChange) = rememberPreference(HaloExtra.EqualizerPresetKey, -1)
    val (levelsRaw, onLevelsChange) = rememberPreference(HaloExtra.EqualizerLevelsKey, "")
    val (bass, onBassChange) = rememberPreference(HaloExtra.EqualizerBassKey, 0)

    var bandCount by remember { mutableIntStateOf(0) }
    var levels by remember { mutableStateOf(IntArray(0)) }
    var presets by remember { mutableStateOf(emptyList<String>()) }
    var selectedPreset by remember { mutableIntStateOf(presetRaw) }

    LaunchedEffect(playerConnection) {
        playerConnection?.player?.audioSessionId?.let { HaloEqualizer.attach(it) }
        bandCount = HaloEqualizer.bandCount
        presets = HaloEqualizer.presetNames
        val stored = HaloEqualizer.parseLevels(levelsRaw)
        levels = if (stored.size == bandCount && bandCount > 0) stored else HaloEqualizer.defaultLevels()
        HaloEqualizer.apply(enabled, levels, bass)
    }

    val range = HaloEqualizer.levelRangeMb()

    fun pushLevels(newLevels: IntArray) {
        levels = newLevels
        onLevelsChange(HaloEqualizer.encodeLevels(newLevels))
        HaloEqualizer.apply(enabled, newLevels, bass)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                    )
                )
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(
                Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)
                )
            )

            PreferenceGroupTitle(title = stringResource(R.string.equalizer))
            SwitchPreference(
                title = { Text(stringResource(R.string.equalizer_enabled)) },
                checked = enabled,
                onCheckedChange = {
                    onEnabledChange(it)
                    HaloEqualizer.apply(it, levels, bass)
                },
            )

            if (bandCount == 0 || !HaloEqualizer.isAvailable) {
                Text(
                    text = "The equalizer is not available on this audio output.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            } else {
                if (presets.isNotEmpty()) {
                    PreferenceGroupTitle(title = stringResource(R.string.equalizer_preset))
                    LazyRow(
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(presets) { index, name ->
                            HaloChip(
                                label = name,
                                selected = selectedPreset == index,
                                onClick = {
                                    selectedPreset = index
                                    onPresetChange(index)
                                    HaloEqualizer.applyPreset(index)?.let { presetLevels ->
                                        levels = presetLevels
                                        onLevelsChange(HaloEqualizer.encodeLevels(presetLevels))
                                        HaloEqualizer.apply(enabled, presetLevels, bass)
                                    }
                                },
                            )
                        }
                    }
                }

                PreferenceGroupTitle(title = "Bands")
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)) {
                    for (index in 0 until bandCount) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = HaloEqualizer.centerFrequencyLabel(index),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(end = 8.dp),
                            )
                            HaloSlider(
                                value = levels.getOrElse(index) { 0 }.toFloat(),
                                onValueChange = { value ->
                                    val next = levels.copyOf()
                                    if (index < next.size) next[index] = value.toInt()
                                    selectedPreset = -1
                                    onPresetChange(-1)
                                    pushLevels(next)
                                },
                                valueRange = range.first.toFloat()..range.last.toFloat(),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${levels.getOrElse(index) { 0 } / 100}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }

                PreferenceGroupTitle(title = stringResource(R.string.bass_boost))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 18.dp),
                ) {
                    HaloSlider(
                        value = bass.toFloat(),
                        onValueChange = {
                            onBassChange(it.toInt())
                            HaloEqualizer.apply(enabled, levels, it.toInt())
                        },
                        valueRange = 0f..1000f,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${bass * 100 / 1000}%",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }

        HaloTopAppBar(
            title = { Text(stringResource(R.string.equalizer), fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }
}
