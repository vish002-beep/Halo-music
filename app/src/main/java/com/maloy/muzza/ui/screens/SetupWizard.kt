package com.maloy.muzza.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicVideo
import androidx.compose.material.icons.rounded.NotInterested
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.R
import com.maloy.muzza.constants.ContentLanguageKey
import com.maloy.muzza.constants.FirstSetupPassed
import com.maloy.muzza.constants.HaloLanguageNames
import com.maloy.muzza.constants.LanguageCodeToName
import com.maloy.muzza.constants.MusicLanguages
import com.maloy.muzza.constants.MusicLanguagesKey
import com.maloy.muzza.constants.SYSTEM_DEFAULT
import com.maloy.muzza.ui.halo.HaloRoseGold
import com.maloy.muzza.ui.screens.settings.haloShimmerSheen
import com.maloy.muzza.utils.rememberPreference

@Composable
fun SetupWizard(
    navController: NavController,
) {
    val layoutDirection = LocalLayoutDirection.current

    val (firstSetupPassed, onFirstSetupPassedChange) = rememberPreference(FirstSetupPassed, defaultValue = false)
    val (contentLanguage, onContentLanguageChange) =
        rememberPreference(ContentLanguageKey, defaultValue = SYSTEM_DEFAULT)
    // Music languages (the catalogue), multi-select. The first pick also becomes the primary
    // language used for the app's requests.
    val (musicLanguagesRaw, onMusicLanguagesChange) = rememberPreference(MusicLanguagesKey, "")
    val musicLanguages = remember(musicLanguagesRaw) {
        MusicLanguages.selected(musicLanguagesRaw, null)
    }

    var position by remember {
        mutableIntStateOf(0)
    }
    var languageQuery by remember {
        mutableStateOf("")
    }

    // Welcome, then the music language. Recommendations are useless until we know the language,
    // so it is asked once, here, instead of being buried in Settings.
    val MAX_POS = 1

    if (position > 0) {
        BackHandler {
            position -= 1
        }
    }

    // Once, as an effect. Calling navigateUp from the composition body ran it again on every
    // recomposition, which could pop the whole back stack and take the activity with it.
    LaunchedEffect(firstSetupPassed) {
        if (firstSetupPassed) navController.navigateUp()
    }

    val navBar = @Composable {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    if (position > 0) {
                        position -= 1
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.back),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                    contentDescription = null
                )
            }

            LinearProgressIndicator(
                progress = { position.toFloat() / MAX_POS },
                strokeCap = StrokeCap.Butt,
                drawStopIndicator = {},
                modifier = Modifier
                    .weight(1f, false)
                    .height(8.dp)
                    .padding(2.dp)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    if (position < MAX_POS) {
                        position += 1
                    }
                }
            ) {
                Text(
                    text = stringResource(R.string.next),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                    contentDescription = null
                )
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (position > 0 && position < MAX_POS) {
                Box(
                    Modifier
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom))
                        .fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceAround,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        navBar()
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .padding(
                    PaddingValues(
                        start = paddingValues.calculateStartPadding(layoutDirection),
                        top = 0.dp,
                        end = paddingValues.calculateEndPadding(layoutDirection),
                        bottom = paddingValues.calculateBottomPadding()
                    )
                )
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(WindowInsets.systemBars.asPaddingValues().calculateTopPadding() + 16.dp))

                when (position) {
                    0 -> {
                        Box(
                            modifier = Modifier
                                .size(width = 134.dp, height = 88.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_halo_mark),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(8.dp)
                                    .clickable { }
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .haloShimmerSheen()
                            )
                        }
                        Column(verticalArrangement = Arrangement.Center) {
                            Text(
                                text = "Welcome to HALO",
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 48.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MusicVideo,
                                    contentDescription = null,
                                    tint = HaloRoseGold
                                )
                                Text(
                                    text = stringResource(R.string.yt_music_fingertips),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotInterested,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    contentDescription = null
                                )
                                Text(
                                    text = stringResource(R.string.ad_free_playback),
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sync,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    contentDescription = null
                                )
                                Text(
                                    text = stringResource(R.string.ytm_account_sync),
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier
                                        .padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 48.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    navController.navigate("settings/backup_restore")
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.i_have_a_backup),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }

                            TextButton(
                                onClick = {
                                    position = 1
                                }
                            ) {
                                Text(
                                    text = stringResource(R.string.next),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp)
                        ) {
                            Text(
                                text = "Pick your music languages",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "This is about the music, not the app: the home feed, charts " +
                                    "and the Recommended shelf follow it. Pick as many as you listen " +
                                    "to — the first one leads. You can change it any time in " +
                                    "Settings  ›  Content.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            Spacer(Modifier.height(14.dp))
                            OutlinedTextField(
                                value = languageQuery,
                                onValueChange = { languageQuery = it },
                                singleLine = true,
                                label = { Text("Search languages") },
                                leadingIcon = {
                                    Icon(
                                        painter = painterResource(R.drawable.search),
                                        contentDescription = null
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = HaloRoseGold,
                                    focusedLabelColor = HaloRoseGold,
                                    cursorColor = HaloRoseGold,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            SetupLanguageRow(
                                label = "Follow my phone",
                                selected = musicLanguages.isEmpty(),
                                onClick = {
                                    onMusicLanguagesChange("")
                                    onContentLanguageChange(SYSTEM_DEFAULT)
                                }
                            )
                            val languageNeedle = languageQuery.trim().lowercase()
                            // English names: the step is searched by typing, so it has to match
                            // "telugu", not only "తెలుగు".
                            HaloLanguageNames.pickerEntries
                                .filter {
                                    languageNeedle.isEmpty() ||
                                        it.second.lowercase().contains(languageNeedle) ||
                                        it.first.lowercase().contains(languageNeedle)
                                }
                                .sortedBy { it.second }
                                .forEach { (code, name) ->
                                    SetupLanguageRow(
                                        label = name,
                                        selected = musicLanguages.contains(code),
                                        onClick = {
                                            val next = if (musicLanguages.contains(code)) {
                                                musicLanguages - code
                                            } else {
                                                (musicLanguages + code)
                                                    .take(MusicLanguages.MAX_LANGUAGES)
                                            }
                                            onMusicLanguagesChange(MusicLanguages.encode(next))
                                            onContentLanguageChange(
                                                next.firstOrNull() ?: SYSTEM_DEFAULT
                                            )
                                        }
                                    )
                                }
                            Spacer(Modifier.height(96.dp))
                        }
                    }
                }
            }

            if (position == 0 || position == MAX_POS) {
                // A gold pill, not a floating icon button: one clear action, spelled out.
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(HaloRoseGold)
                        .clickable {
                            if (position < MAX_POS) {
                                position += 1
                            } else {
                                navController.navigate("home")
                                onFirstSetupPassedChange(true)
                                navController.navigateUp()
                            }
                        }
                        .padding(horizontal = 22.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = if (position < MAX_POS) "Next" else "Start listening",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF140D09),
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFF140D09),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
@Composable
private fun SetupLanguageRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 1.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) HaloRoseGold.copy(alpha = 0.13f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) HaloRoseGold
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = HaloRoseGold,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
