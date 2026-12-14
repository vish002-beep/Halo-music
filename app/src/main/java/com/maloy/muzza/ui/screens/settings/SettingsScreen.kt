package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.maloy.muzza.BuildConfig
import com.maloy.muzza.LocalDatabase
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.R
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.maloy.muzza.constants.AudioNormalizationKey
import com.maloy.muzza.constants.AutoLoadMoreKey
import com.maloy.muzza.constants.AutoPlaySongWhenBluetoothDeviceConnectedKey
import com.maloy.muzza.constants.AutoQueueSimilarKey
import com.maloy.muzza.constants.AutoSkipNextOnErrorKey
import com.maloy.muzza.constants.AudioQualityKey
import com.maloy.muzza.constants.ContentCountryKey
import com.maloy.muzza.constants.ContentLanguageKey
import com.maloy.muzza.constants.CrossfadeDurationKey
import com.maloy.muzza.constants.CrossfadeEnabledKey
import com.maloy.muzza.constants.CrossfadeGaplessKey
import com.maloy.muzza.constants.DarkModeKey
import com.maloy.muzza.constants.DefaultOpenTabKey
import com.maloy.muzza.constants.DynamicThemeKey
import com.maloy.muzza.constants.EnableKugouKey
import com.maloy.muzza.constants.EnableLrcLibKey
import com.maloy.muzza.constants.EnableSimpMusicKey
import com.maloy.muzza.constants.GridCellSizeKey
import com.maloy.muzza.constants.HaloBackdropPresetKey
import com.maloy.muzza.constants.HaloCoverBlurKey
import com.maloy.muzza.constants.HaloCoverStyleKey
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.constants.HaloPlayerBackdrop
import com.maloy.muzza.constants.HaloPlayerBackdropKey
import com.maloy.muzza.constants.HaloPresetKey
import com.maloy.muzza.constants.HaloWrap
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.HideExplicitKey
import com.maloy.muzza.constants.LyricFontSizeKey
import com.maloy.muzza.constants.LyricTrimKey
import com.maloy.muzza.constants.LyricsGlowKey
import com.maloy.muzza.constants.LyricsTextPositionKey
import com.maloy.muzza.constants.LyricsTintKey
import com.maloy.muzza.constants.MiniPlayerStyleKey
import com.maloy.muzza.constants.MultilineLrcKey
import com.maloy.muzza.constants.MusicLanguagesKey
import com.maloy.muzza.constants.PersistentQueueKey
import com.maloy.muzza.constants.PlayerBackgroundStyleKey
import com.maloy.muzza.constants.PlayerStyleKey
import com.maloy.muzza.constants.PreferredLyricsProviderKey
import com.maloy.muzza.constants.PureBlackKey
import com.maloy.muzza.constants.SelectedThemeColorKey
import com.maloy.muzza.constants.ShowContentFilterKey
import com.maloy.muzza.constants.ShowRecentActivityKey
import com.maloy.muzza.constants.SkipSilenceKey
import com.maloy.muzza.constants.SliderStyleKey
import com.maloy.muzza.constants.SongDurationTimeSkipKey
import com.maloy.muzza.constants.StopMusicOnTaskClearKey
import com.maloy.muzza.constants.StopPlayingSongWhenMinimumVolumeKey
import com.maloy.muzza.constants.ThumbnailCornerRadiusV2Key
import com.maloy.muzza.constants.YtmSyncKey
import com.maloy.muzza.ui.halo.HaloBackdropPreset
import com.maloy.muzza.ui.halo.HaloPresetBackdrop
import com.maloy.muzza.utils.dataStore
import kotlinx.coroutines.launch
import com.maloy.muzza.ui.component.ChipsRow
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.halo.BackTapQuickPlay
import com.maloy.muzza.ui.halo.BackTapSensitivity
import com.maloy.muzza.ui.halo.BackTapWhilePlaying
import com.maloy.muzza.ui.halo.HaloProgressSlider
import com.maloy.muzza.ui.halo.HaloSwitch
import com.maloy.muzza.ui.halo.ManiacShockwave
import com.maloy.muzza.ui.halo.haloPlate
import com.maloy.muzza.ui.halo.haloToast
import com.maloy.muzza.ui.halo.maniacPress
import com.maloy.muzza.ui.wrap.HaloWrapNotifier
import com.maloy.muzza.ui.wrap.HaloWrapViewModel
import com.maloy.muzza.utils.SystemBackTapChecker
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference
import com.maloy.muzza.ui.component.PreferenceEntry
import com.maloy.muzza.ui.component.SwitchPreference
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import kotlin.math.roundToInt

/**
 * The settings index. Groups are ordered by what a listener changes most: how the app looks, how
 * it sounds, then the library, then account and data. Every row states what it opens, so the page
 * can be scanned instead of read.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    // Turning Maniac mode on is meant to be felt immediately: a shockwave over the whole page
    // plus a haptic tick, so there is no doubt something changed.
    var maniacShock by remember { mutableStateOf(false) }

    // A short page is easy to scan, but a listener who knows what they want should not have to
    // read every group. Typing here asks the same rows a single question and shows the answer.
    var settingsSearch by remember { mutableStateOf("") }
    val searchQuery = settingsSearch.trim()
    val searchMatches = remember(searchQuery) {
        if (searchQuery.isEmpty()) emptyList() else settingsTargets.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.description.contains(searchQuery, ignoreCase = true)
        }
    }

    val context = LocalContext.current

    // One group can go back to its defaults without touching the other groups.
    var pendingReset by remember { mutableStateOf<SectionReset?>(null) }
    val resetScope = rememberCoroutineScope()

    // The developer row posts the real recap notification. A tap on it opens the recap through
    // the same link the annual launch uses, so the whole path can be tested before launch.
    val postTestNotification: () -> Unit = {
        val posted = HaloWrapNotifier.show(context, HaloWrapViewModel.PREVIEW_EDITION)
        context.haloToast(
            if (posted) "Notification sent. Tap it to open the recap."
            else "Allow notifications first to see the recap notification."
        )
    }
    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) postTestNotification()
        else context.haloToast("Allow notifications first to see the recap notification.")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
                )
            )
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(
                    WindowInsetsSides.Top
                )
            )
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .size(width = 110.dp, height = 70.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(NavigationBarDefaults.Elevation))
        ) {
            Image(
                painterResource(R.drawable.ic_halo_mark),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .matchParentSize()
                    .padding(8.dp)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .haloShimmerSheen()
            )
        }

        Text(
            text = "HALO",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 6.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
        )
        Text(
            text = "Your Music. Your Style.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(Modifier.height(10.dp))

        OutlinedTextField(
            value = settingsSearch,
            onValueChange = { settingsSearch = it },
            placeholder = { Text("Search settings") },
            leadingIcon = { Icon(painterResource(R.drawable.search), null) },
            trailingIcon = {
                if (settingsSearch.isNotEmpty()) {
                    IconButton(onClick = { settingsSearch = "" }, onLongClick = {}) {
                        Icon(painterResource(R.drawable.close), null)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Spacer(Modifier.height(6.dp))

        if (searchQuery.isNotEmpty()) {
            HaloSettingsGroup("Results") {
                if (searchMatches.isEmpty()) {
                    Text(
                        text = "No setting matches \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    )
                } else {
                    searchMatches.forEach { target ->
                        PreferenceEntry(
                            title = { Text(target.title) },
                            description = target.description,
                            icon = { Icon(painterResource(target.icon), null) },
                            onClick = { navController.navigate(target.route) },
                        )
                    }
                }
            }
        }

        if (searchQuery.isEmpty()) {
        HaloSettingsGroup("Look") {
            PreferenceEntry(
                title = { Text("HALO look") },
                description = "Wallpaper, preset, accent, cards and motion",
                icon = { Icon(painterResource(R.drawable.palette), null) },
                onClick = { navController.navigate("settings/appearance/personalize") }
            )
            PreferenceEntry(
                title = { Text("Theme and layout") },
                description = "Dark mode, player, grid, navigation bar",
                icon = { Icon(painterResource(R.drawable.settings), null) },
                onClick = { navController.navigate("settings/appearance") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.home_shelves)) },
                description = "Reorder, hide and pick the extra language shelf",
                icon = { Icon(painterResource(R.drawable.tune), null) },
                onClick = { navController.navigate("settings/appearance/shelves") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.widget_settings)) },
                description = "Colours, corner style and what the widget shows",
                icon = { Icon(painterResource(R.drawable.home), null) },
                onClick = { navController.navigate("settings/appearance/widget") }
            )
            // Motion and gestures belong to the look: they change how the app moves, not what
            // it does. One group instead of three keeps the page short.
            ManiacModeRow(onActivated = { maniacShock = true })
            SpatialPlayerRow()
            TiltRangeRow()
            BackTapQuickPlaySection()
            HaloResetRow { pendingReset = LookReset }
        }

        // The photo and the cover player sit in their own group. They do not hide inside the
        // look entry, and the blur switch works from here in one tap.
        HaloSettingsGroup("Cover and background") {
            val (heroVersion, _) = rememberPreference(HeroImageVersionKey, 0L)
            val (coverBlur, onCoverBlurChange) = rememberPreference(HaloCoverBlurKey, 18f)
            PreferenceEntry(
                title = { Text("Background photo") },
                description = if (heroVersion > 0L) {
                    "Your photo is set · tap to change or remove it"
                } else {
                    "Choose a photo for Home and the player"
                },
                icon = { Icon(painterResource(R.drawable.image), null) },
                onClick = { navController.navigate("settings/appearance/personalize") }
            )
            SwitchPreference(
                title = { Text("Blur below the controls") },
                description = if (coverBlur > 0f) {
                    "Cover player: sharp at the top, softer under the music controls"
                } else {
                    "Off: the whole cover photo stays sharp"
                },
                icon = { Icon(painterResource(R.drawable.gradient), null) },
                checked = coverBlur > 0f,
                onCheckedChange = { on -> onCoverBlurChange(if (on) 18f else 0f) },
            )
        }

        HaloSettingsGroup("Playback") {
            PreferenceEntry(
                title = { Text(stringResource(R.string.player_and_audio)) },
                description = "Playback, audio quality and queue behaviour",
                icon = { Icon(painterResource(R.drawable.play), null) },
                onClick = { navController.navigate("settings/player") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.equalizer)) },
                description = "Bands, bass and presets",
                icon = { Icon(painterResource(R.drawable.equalizer), null) },
                onClick = { navController.navigate("settings/player/equalizer") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.lyrics)) },
                description = "Appearance, timing offset and animation",
                icon = { Icon(painterResource(R.drawable.lyrics), null) },
                onClick = { navController.navigate("settings/player/lyrics") }
            )
            HaloResetRow { pendingReset = PlaybackReset }
        }

        HaloSettingsGroup("Library") {
            PreferenceEntry(
                title = { Text("Content and languages") },
                description = "Music languages, explicit songs and the home feed",
                icon = { Icon(painterResource(R.drawable.language), null) },
                onClick = { navController.navigate("settings/content") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.storage)) },
                description = "Downloads, cache and local files",
                icon = { Icon(painterResource(R.drawable.storage), null) },
                onClick = { navController.navigate("settings/storage") }
            )
            HaloResetRow { pendingReset = LibraryReset }
        }

        HaloSettingsGroup("Account") {
            PreferenceEntry(
                title = { Text(stringResource(R.string.account)) },
                description = "YouTube Music account and listening profile",
                icon = { Icon(painterResource(R.drawable.person), null) },
                onClick = { navController.navigate("settings/account") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.privacy)) },
                description = "History, search history and permissions",
                icon = { Icon(painterResource(R.drawable.security), null) },
                onClick = { navController.navigate("settings/privacy") }
            )
            PreferenceEntry(
                title = { Text(stringResource(R.string.backup_restore)) },
                description = "Save or restore your library and settings",
                icon = { Icon(painterResource(R.drawable.restore), null) },
                onClick = { navController.navigate("settings/backup_restore") }
            )
            HaloResetRow { pendingReset = AccountReset }
        }

        HaloSettingsGroup("About") {
            PreferenceEntry(
                title = { Text("About HALO") },
                description = "Version, credit and what this build is",
                icon = { Icon(painterResource(R.drawable.info), null) },
                onClick = { navController.navigate("settings/about") }
            )
            PreferenceEntry(
                title = { Text("Preview HALO WRAP 2026") },
                description = "Open this year's recap now, in preview mode",
                icon = { Icon(painterResource(R.drawable.trending_up), null) },
                onClick = { navController.navigate("halo_wrap") }
            )
            PreferenceEntry(
                title = { Text("Send Test Notification") },
                description = "Posts the recap notification; a tap opens the recap",
                icon = { Icon(painterResource(R.drawable.notification_on), null) },
                onClick = {
                    val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED

                    if (needsPermission) {
                        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        postTestNotification()
                    }
                }
            )
        }
        }

        Spacer(Modifier.height(24.dp))
        Text(
            text = "HALO · made by VISHRANTH",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 2.4.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { navController.navigate("settings/about") }
                .padding(horizontal = 12.dp, vertical = 6.dp),
        )
        Spacer(Modifier.height(30.dp))
    }
    HaloTopAppBar(
        title = { Text(stringResource(R.string.settings)) }, navigationIcon = {
            IconButton(
                onClick = { navController.navigate("home") },
                onLongClick = { navController.navigate("home") },
            ) {
                Icon(
                    painterResource(R.drawable.arrow_back), contentDescription = null
                )
            }
        }, scrollBehavior = scrollBehavior
    )

    ManiacShockwave(
        playing = maniacShock,
        onFinished = { maniacShock = false },
    )

    // A reset changes many rows at once, so it asks first and names the group it will touch.
    pendingReset?.let { section ->
        AlertDialog(
            onDismissRequest = { pendingReset = null },
            title = { Text("Reset ${section.label}?") },
            text = {
                Text(
                    "Every setting in this group goes back to its default. Your other groups " +
                        "keep your choices."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingReset = null
                        resetScope.launch {
                            context.dataStore.edit { prefs ->
                                section.keys.forEach { prefs.removeKey(it) }
                            }
                        }
                        context.haloToast("${section.label} is back to the defaults.")
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReset = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

/** The last row of a group: it puts that group, and only that group, back to its defaults. */
@Composable
private fun HaloResetRow(onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.restore),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = "Reset this section",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * The Maniac mode switch: title, what it does, and the honest warning. Off by default, and the
 * whole row is the target so it is easy to hit without aiming at the switch.
 */
@Composable
private fun ManiacModeRow(onActivated: () -> Unit) {
    val (maniac, onManiacChange) = rememberPreference(HaloExtra.ManiacModeKey, false)
    val haptic = LocalHapticFeedback.current

    fun toggle(next: Boolean) {
        onManiacChange(next)
        if (next) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onActivated()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .haloPlate()
            .maniacPress()
            .clickable { toggle(!maniac) }
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.tune),
                contentDescription = null,
                tint = if (maniac) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Maniac mode",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            HaloSwitch(
                checked = maniac,
                onCheckedChange = { toggle(it) },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Spring-loaded buttons, flying particles, 3D shelves and cinematic screen " +
                "changes. Every tap, swipe and page gets the full show.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Not recommended for low-end devices: the extra motion costs battery and " +
                "frame rate on older phones.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * The 3D Spatial Player switch, directly under Maniac mode. It is its own feature: the player
 * splits into depth layers whether or not the rest of the motion layer is on.
 */
@Composable
private fun SpatialPlayerRow() {
    val (spatial, onSpatialChange) = rememberPreference(HaloExtra.SpatialPlayerKey, false)
    val haptic = LocalHapticFeedback.current

    fun toggle(next: Boolean) {
        onSpatialChange(next)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .haloPlate()
            .maniacPress()
            .clickable { toggle(!spatial) }
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.grid_view),
                contentDescription = null,
                tint = if (spatial) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "3D Spatial Player",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            HaloSwitch(
                checked = spatial,
                onCheckedChange = { toggle(it) },
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Tilt the phone, or drag the artwork, and the full player splits into layers: " +
                "the background drifts the other way, the controls float up on glass, and the " +
                "cover leans up to 20° in your hand. Works on its own or with Maniac mode.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * How far the player artwork may lean. The sensor's speed per degree of hand movement is fixed,
 * so a larger range does not make the cover twitchier — it only lets it go further at full tilt.
 */
@Composable
private fun TiltRangeRow() {
    val (storedRange, onRangeChange) = rememberPreference(HaloExtra.TiltRangeKey, 20)
    // A draft value: the preference is written once the finger lifts, not on every drag frame.
    var draft by remember(storedRange) { mutableFloatStateOf(storedRange.toFloat()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .haloPlate()
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                painter = painterResource(R.drawable.tune),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = "Tilt range",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${draft.roundToInt()}°",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(2.dp))
        HaloProgressSlider(
            value = draft,
            onValueChange = { draft = it },
            valueRange = 10f..35f,
            steps = 4,
            onValueChangeFinished = { onRangeChange(draft.roundToInt()) },
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = "How far the artwork leans when you tilt the phone all the way. The speed of " +
                "the movement does not change with this: 20° is the default.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Amber that reads as a warning on both the light and the dark theme. */
private val BackTapAmber = Color(0xFFFFB300)

/**
 * Back-Tap Quick Play: the switch, the honest warning about a back-tap the phone already owns,
 * the playlist it should start and how hard the tap has to be.
 */
@Composable
private fun BackTapQuickPlaySection() {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val haptic = LocalHapticFeedback.current
    val (enabled, onEnabledChange) = rememberPreference(HaloExtra.BackTapQuickPlayKey, false)
    val (selection, onSelectionChange) = rememberPreference(HaloExtra.BackTapPlaylistKey, "")
    var sensitivity by rememberEnumPreference(
        HaloExtra.BackTapSensitivityKey,
        BackTapSensitivity.MEDIUM,
    )
    var whilePlaying by rememberEnumPreference(
        HaloExtra.BackTapWhilePlayingKey,
        BackTapWhilePlaying.PAUSED,
    )
    var showPicker by remember { mutableStateOf(false) }

    val savedPlaylists by remember { database.playlistsByNameAsc() }
        .collectAsState(initial = emptyList())
    val localPlaylists by remember { database.localPlaylistsByNameAsc() }
        .collectAsState(initial = emptyList())
    // Playlists that exist only on this device are stored with bookmarkedAt = null, so the library
    // query above skips them. Merge both lists so every playlist the listener made is offered.
    val playlists = remember(savedPlaylists, localPlaylists) {
        (savedPlaylists + localPlaylists)
            .distinctBy { it.playlist.id }
            .sortedBy { it.playlist.name.lowercase() }
    }

    // Re-checked on every resume: the listener may have just switched the system gesture off in
    // system Settings and come straight back, and the banner has to go away on its own.
    val lifecycleOwner = LocalLifecycleOwner.current
    val status by produceState(
        initialValue = SystemBackTapChecker.Status.OEM_HINT,
        enabled,
    ) {
        fun readStatus() = if (enabled) {
            SystemBackTapChecker.check(context)
        } else {
            SystemBackTapChecker.Status.OEM_HINT
        }

        value = readStatus()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) value = readStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            awaitCancellation()
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val selectedName = when {
        selection == BackTapQuickPlay.LikedMix -> "Liked songs"
        selection == BackTapQuickPlay.LocalMix -> "On this device"
        selection.startsWith(BackTapQuickPlay.PlaylistPrefix) -> playlists.firstOrNull {
            it.playlist.id == selection.removePrefix(BackTapQuickPlay.PlaylistPrefix)
        }?.playlist?.name ?: "Choose a playlist"

        else -> "Choose a playlist"
    }

    fun toggle(next: Boolean) {
        onEnabledChange(next)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .haloPlate()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .maniacPress()
                .clickable { toggle(!enabled) }
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.tune),
                contentDescription = null,
                tint = if (enabled) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Back-Tap Quick Play",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Double-tap the back of your phone while HALO is open to start your " +
                        "chosen playlist.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            HaloSwitch(
                checked = enabled,
                onCheckedChange = { toggle(it) },
            )
        }

        if (enabled) {
            if (status == SystemBackTapChecker.Status.CONFLICT_DETECTED) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = BackTapAmber.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "System Quick Tap / Back-Tap is active on your device and " +
                                "may trigger alongside HALO",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = BackTapAmber,
                        )
                        TextButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                                } catch (_: Throwable) {
                                }
                            },
                        ) {
                            Text(text = "Open system Settings", color = BackTapAmber)
                        }
                    }
                }
            } else {
                Text(
                    text = "If both gestures fire, switch your phone's own back-tap off in " +
                        "system Settings.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPicker = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quick-Play Playlist",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = selectedName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = "Change",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = "Sensitivity",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ChipsRow(
                chips = listOf(
                    BackTapSensitivity.LOW to "Low",
                    BackTapSensitivity.MEDIUM to "Medium",
                    BackTapSensitivity.HIGH to "High",
                ),
                currentValue = sensitivity,
                onValueUpdate = { sensitivity = it },
                modifier = Modifier.padding(vertical = 6.dp),
            )

            Spacer(Modifier.height(6.dp))
            Text(
                text = "While music is playing",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            ChipsRow(
                chips = listOf(
                    BackTapWhilePlaying.PAUSED to "Paused only",
                    BackTapWhilePlaying.ASK to "Ask first",
                    BackTapWhilePlaying.ALWAYS to "Always",
                ),
                currentValue = whilePlaying,
                onValueUpdate = { whilePlaying = it },
                modifier = Modifier.padding(vertical = 6.dp),
            )
            Text(
                text = when (whilePlaying) {
                    BackTapWhilePlaying.PAUSED -> "A tap does nothing while a song is playing, " +
                        "so an accidental one cannot cut the song. It still works from silence " +
                        "or a pause."

                    BackTapWhilePlaying.ASK -> "A tap asks before it replaces the song that is " +
                        "playing."

                    BackTapWhilePlaying.ALWAYS -> "A tap replaces whatever is playing and starts " +
                        "the quick-play playlist from its first song."
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showPicker) {
        AlertDialog(
            onDismissRequest = { showPicker = false },
            title = { Text(text = "Quick-Play Playlist") },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    BackTapPickerHeader(text = "Smart mixes")
                    BackTapPickerRow(
                        label = "Liked songs",
                        detail = null,
                        selected = selection == BackTapQuickPlay.LikedMix,
                        onClick = {
                            onSelectionChange(BackTapQuickPlay.LikedMix)
                            showPicker = false
                        },
                    )
                    BackTapPickerRow(
                        label = "On this device",
                        detail = null,
                        selected = selection == BackTapQuickPlay.LocalMix,
                        onClick = {
                            onSelectionChange(BackTapQuickPlay.LocalMix)
                            showPicker = false
                        },
                    )

                    BackTapPickerHeader(text = "Your playlists")
                    if (playlists.isEmpty()) {
                        Text(
                            text = "No playlists yet — create one in your library first.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    }
                    playlists.forEach { playlist ->
                        val value = BackTapQuickPlay.PlaylistPrefix + playlist.playlist.id
                        BackTapPickerRow(
                            label = playlist.playlist.name,
                            detail = if (playlist.songCount == 1) "1 song" else "${playlist.songCount} songs",
                            selected = selection == value,
                            onClick = {
                                onSelectionChange(value)
                                showPicker = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text(text = "Close")
                }
            },
        )
    }
}

@Composable
private fun BackTapPickerHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
    )
}

@Composable
private fun BackTapPickerRow(
    label: String,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
            )
            if (detail != null) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun HaloSettingsGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        letterSpacing = 1.6.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 30.dp, end = 30.dp, top = 16.dp, bottom = 4.dp),
    )
    Column(modifier = Modifier.fillMaxWidth(), content = content)
}

@Composable
fun PreferenceEntryCard(
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
    icon: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    isEnabled: Boolean = true,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                enabled = isEnabled && onClick != null,
                onClick = onClick ?: {}
            )
            .alpha(if (isEnabled) 1f else 0.5f)
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                icon()
            }
            Spacer(Modifier.width(12.dp))
        }
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f)
        ) {
            ProvideTextStyle(MaterialTheme.typography.titleMedium) {
                title()
            }
        }
    }
}

@Composable
fun UpdateCard(uriHandler: UriHandler) {
    var showUpdateCard by remember { mutableStateOf(false) }
    var latestVersion by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val newVersion = checkForUpdates()
        if (newVersion != null && isNewerVersion(newVersion, BuildConfig.VERSION_NAME)) {
            showUpdateCard = true
            latestVersion = newVersion
        } else {
            showUpdateCard = false
        }
    }

    if (showUpdateCard) {
        Spacer(Modifier.height(25.dp))
        ElevatedCard(
            elevation = CardDefaults.cardElevation(
                defaultElevation = 6.dp
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(120.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
            shape = RoundedCornerShape(38.dp),
            onClick = {
                uriHandler.openUri("https://github.com/Maloy-Android/Muzza/releases/latest")
            }
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${stringResource(R.string.NewVersion)} $latestVersion",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 17.sp,
                        fontFamily = FontFamily.Monospace
                    ),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

suspend fun checkForUpdates(): String? = withContext(Dispatchers.IO) {
    try {
        val url = URL("https://api.github.com/repos/Maloy-Android/Muzza/releases/latest")
        val connection = url.openConnection()
        connection.connect()
        val json = connection.getInputStream().bufferedReader().use { it.readText() }
        val jsonObject = JSONObject(json)
        return@withContext jsonObject.getString("tag_name")
    } catch (e: Exception) {
        e.printStackTrace()
        return@withContext null
    }
}

fun isNewerVersion(remoteVersion: String, currentVersion: String): Boolean {
    val remote = remoteVersion.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }
    val current = currentVersion.removePrefix("v").split(".").map { it.toIntOrNull() ?: 0 }

    for (i in 0 until maxOf(remote.size, current.size)) {
        val r = remote.getOrNull(i) ?: 0
        val c = current.getOrNull(i) ?: 0
        if (r > c) return true
        if (r < c) return false
    }
    return false
}

/**
 * One group's reset. Every key it owns goes back to the app default, because a removed key is read
 * as the default everywhere. Nothing is guessed, so no value can drift from the shipped default.
 */
private data class SectionReset(
    val label: String,
    val keys: List<Preferences.Key<*>>,
)

@Suppress("UNCHECKED_CAST")
private fun MutablePreferences.removeKey(key: Preferences.Key<*>) {
    remove(key as Preferences.Key<Any?>)
}

private val LookReset = SectionReset(
    label = "Look",
    keys = listOf(
        HaloPresetKey,
        HaloPlayerBackdropKey,
        HaloBackdropPresetKey,
        HaloCoverStyleKey,
        HaloCoverBlurKey,
        HaloExtra.ManiacModeKey,
        HaloExtra.SpatialPlayerKey,
        HaloExtra.TiltRangeKey,
        HaloExtra.BackTapQuickPlayKey,
        HaloExtra.BackTapSensitivityKey,
        HaloExtra.BackTapWhilePlayingKey,
        HaloExtra.BackTapPlaylistKey,
        PlayerBackgroundStyleKey,
        PlayerStyleKey,
        MiniPlayerStyleKey,
        DynamicThemeKey,
        DarkModeKey,
        PureBlackKey,
        SelectedThemeColorKey,
        GridCellSizeKey,
        DefaultOpenTabKey,
        SliderStyleKey,
        ThumbnailCornerRadiusV2Key,
    ),
)

private val PlaybackReset = SectionReset(
    label = "Playback",
    keys = listOf(
        AudioQualityKey,
        SkipSilenceKey,
        AudioNormalizationKey,
        PersistentQueueKey,
        CrossfadeEnabledKey,
        CrossfadeDurationKey,
        CrossfadeGaplessKey,
        AutoSkipNextOnErrorKey,
        AutoLoadMoreKey,
        AutoQueueSimilarKey,
        StopMusicOnTaskClearKey,
        AutoPlaySongWhenBluetoothDeviceConnectedKey,
        StopPlayingSongWhenMinimumVolumeKey,
        SongDurationTimeSkipKey,
        LyricsTextPositionKey,
        LyricFontSizeKey,
        LyricsTintKey,
        LyricsGlowKey,
        PreferredLyricsProviderKey,
    ),
)

private val LibraryReset = SectionReset(
    label = "Library",
    keys = listOf(
        ContentLanguageKey,
        MusicLanguagesKey,
        ContentCountryKey,
        HideExplicitKey,
        MultilineLrcKey,
        LyricTrimKey,
        EnableKugouKey,
        EnableLrcLibKey,
        EnableSimpMusicKey,
        ShowContentFilterKey,
        ShowRecentActivityKey,
    ),
)

private val AccountReset = SectionReset(
    label = "Account",
    keys = listOf(
        YtmSyncKey,
    ),
)

/** One settings page, written the way the search field reads it. */
private data class SettingsTarget(
    val title: String,
    val description: String,
    val route: String,
    val icon: Int,
)

/** Every page the index can open. The search field filters this list only. */
private val settingsTargets = listOf(
    SettingsTarget("HALO look", "Wallpaper, preset, accent, cards and motion", "settings/appearance/personalize", R.drawable.palette),
    SettingsTarget("Theme and layout", "Dark mode, player, grid, navigation bar", "settings/appearance", R.drawable.settings),
    SettingsTarget("Home shelves", "Reorder and hide shelves", "settings/appearance/shelves", R.drawable.tune),
    SettingsTarget("Widget", "Widget colours, corners and content", "settings/appearance/widget", R.drawable.home),
    SettingsTarget("Player and audio", "Playback, audio quality and queue", "settings/player", R.drawable.play),
    SettingsTarget("Equalizer", "Bands, bass and presets", "settings/player/equalizer", R.drawable.equalizer),
    SettingsTarget("Lyrics", "Appearance, timing offset and animation", "settings/player/lyrics", R.drawable.lyrics),
    SettingsTarget("Content and languages", "Music languages, explicit songs and feed", "settings/content", R.drawable.language),
    SettingsTarget("Storage", "Downloads, cache and local files", "settings/storage", R.drawable.storage),
    SettingsTarget("Account", "YouTube Music account and profile", "settings/account", R.drawable.person),
    SettingsTarget("Privacy", "History, search history and permissions", "settings/privacy", R.drawable.security),
    SettingsTarget("Backup and restore", "Save or restore your library and settings", "settings/backup_restore", R.drawable.restore),
    SettingsTarget("About HALO", "Version, credit and what this build is", "settings/about", R.drawable.info),
)
