package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.R
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.constants.HaloLanguageNames
import com.maloy.muzza.ui.component.PreferenceEntry
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.component.SwitchPreference
import com.maloy.muzza.ui.halo.HomeShelves
import com.maloy.muzza.utils.rememberPreference

/**
 * Reorder and hide the shelves Home builds itself, and pick the language for the shelf that sits
 * beside the Kannada one. The language list is searchable: it is a long list and the shelf is
 * picked by name, not by scrolling through sixty rows.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeShelvesScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val (orderRaw, onOrderChange) = rememberPreference(
        HaloExtra.HomeShelvesOrderKey,
        HomeShelves.encodeOrder(HomeShelves.all),
    )
    val (hiddenRaw, onHiddenChange) = rememberPreference(HaloExtra.HomeShelvesHiddenKey, "")
    val (languageEnabled, onLanguageEnabledChange) =
        rememberPreference(HaloExtra.HomeLanguageEnabledKey, false)
    val (language, onLanguageChange) = rememberPreference(HaloExtra.HomeLanguageKey, "hi")

    val order = remember(orderRaw) { HomeShelves.parseOrder(orderRaw) }
    val hidden = remember(hiddenRaw) { HomeShelves.parseHidden(hiddenRaw) }

    var showLanguagePicker by remember { mutableStateOf(false) }
    var languageQuery by remember { mutableStateOf("") }

    // English names, not the language's own script: the picker is meant to be searched in the
    // alphabet the listener is typing in, so "kannada" finds Kannada even though its row used to
    // read "ಕನ್ನಡ".
    val languages = remember {
        HaloLanguageNames.pickerEntries
            .filterNot { it.first == "kn" }
            .map { (code, name) -> LanguageEntry(code, name) }
    }
    val filteredLanguages = remember(languageQuery, languages) {
        val needle = languageQuery.trim().lowercase()
        if (needle.isEmpty()) languages
        else languages.filter {
            it.name.lowercase().contains(needle) || it.code.lowercase().contains(needle)
        }
    }

    val currentLanguageName = HaloLanguageNames.of(language)

    if (showLanguagePicker) {
        AlertDialog(
            onDismissRequest = { showLanguagePicker = false },
            title = { Text(stringResource(R.string.choose_language), fontWeight = FontWeight.SemiBold) },
            text = {
                Column {
                    OutlinedTextField(
                        value = languageQuery,
                        onValueChange = { languageQuery = it },
                        singleLine = true,
                        label = { Text(stringResource(R.string.search_languages)) },
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.search),
                                contentDescription = null,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.heightIn(max = 380.dp)) {
                        item(key = "off") {
                            LanguageOptionRow(
                                label = stringResource(R.string.language_shelf_off),
                                selected = !languageEnabled,
                                onClick = {
                                    onLanguageEnabledChange(false)
                                    showLanguagePicker = false
                                },
                            )
                        }
                        items(filteredLanguages, key = { it.code }) { entry ->
                            LanguageOptionRow(
                                label = entry.name,
                                selected = languageEnabled && language == entry.code,
                                onClick = {
                                    onLanguageChange(entry.code)
                                    onLanguageEnabledChange(true)
                                    showLanguagePicker = false
                                },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLanguagePicker = false }) {
                    Text(stringResource(R.string.done))
                }
            },
        )
    }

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

            PreferenceGroupTitle(title = stringResource(R.string.home_shelves))
            Text(
                text = stringResource(R.string.home_shelves_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp),
            )

            order.forEachIndexed { index, key ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = HomeShelves.label(key),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Text(
                            text = HomeShelves.description(key),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        enabled = index > 0,
                        onClick = {
                            onOrderChange(
                                HomeShelves.encodeOrder(HomeShelves.move(order, key, -1))
                            )
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_upward),
                            contentDescription = stringResource(R.string.shelf_move_up),
                        )
                    }
                    IconButton(
                        enabled = index < order.lastIndex,
                        onClick = {
                            onOrderChange(
                                HomeShelves.encodeOrder(HomeShelves.move(order, key, 1))
                            )
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_downward),
                            contentDescription = stringResource(R.string.shelf_move_down),
                        )
                    }
                    com.maloy.muzza.ui.halo.HaloSwitch(
                        checked = key !in hidden,
                        onCheckedChange = { visible ->
                            val next = hidden.toMutableSet()
                            if (visible) next.remove(key) else next.add(key)
                            onHiddenChange(HomeShelves.encodeHidden(next))
                        },
                    )
                }
            }

            PreferenceGroupTitle(title = stringResource(R.string.extra_language_shelf))
            SwitchPreference(
                title = { Text(if (languageEnabled) currentLanguageName else stringResource(R.string.language_shelf_off)) },
                description = if (languageEnabled) {
                    "Shown beside the Kannada shelf on Home"
                } else {
                    "Kannada always keeps its own shelf; this adds one more language"
                },
                checked = languageEnabled,
                onCheckedChange = { enabled ->
                    onLanguageEnabledChange(enabled)
                    if (enabled) showLanguagePicker = true
                },
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.language_shelf)) },
                description = if (languageEnabled) {
                    "$currentLanguageName · tap to change"
                } else {
                    "Tap to choose the language"
                },
                icon = { Icon(painterResource(R.drawable.language), null) },
                onClick = { showLanguagePicker = true },
            )
            Text(
                text = "Type to search all languages instead of scrolling the whole list.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
            )

            Spacer(Modifier.height(24.dp))
        }

        HaloTopAppBar(
            title = { Text(stringResource(R.string.home_shelves), fontWeight = FontWeight.SemiBold) },
            navigationIcon = {
                IconButton(onClick = { navController.navigateUp() }) {
                    Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
                }
            },
            scrollBehavior = scrollBehavior,
        )
    }
}

private data class LanguageEntry(val code: String, val name: String)

@Composable
private fun LanguageOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
