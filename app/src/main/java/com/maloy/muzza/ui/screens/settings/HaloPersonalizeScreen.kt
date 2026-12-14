package com.maloy.muzza.ui.screens.settings

import com.maloy.muzza.ui.halo.HaloTopAppBar

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import com.maloy.muzza.ui.halo.HaloChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import com.maloy.muzza.ui.halo.HaloSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.LocalSnackbarHostState
import com.maloy.muzza.R
import com.maloy.muzza.constants.AdaptiveAtmosphereKey
import com.maloy.muzza.constants.HaloAnimationsKey
import com.maloy.muzza.constants.HaloBackdropPresetKey
import com.maloy.muzza.constants.HaloCoverBlurKey
import com.maloy.muzza.constants.HaloGlassCardBorderKey
import com.maloy.muzza.constants.HaloGlassCardCornerKey
import com.maloy.muzza.constants.HaloGlassCardFillKey
import com.maloy.muzza.constants.HaloGlassCardsKey
import com.maloy.muzza.constants.HaloPlayerBackdrop
import com.maloy.muzza.constants.HaloPlayerBackdropKey
import com.maloy.muzza.constants.HaloPremiumCardTintKey
import com.maloy.muzza.constants.HaloPremiumCardsKey
import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.constants.HaloPresetKey
import com.maloy.muzza.constants.HeroImageAnchorKey
import com.maloy.muzza.constants.HeroImageAnchorXKey
import com.maloy.muzza.constants.HeroImageBlurKey
import com.maloy.muzza.constants.HeroImageBrightnessKey
import com.maloy.muzza.constants.HeroImageFullBleedKey
import com.maloy.muzza.constants.HeroImageScrollBlurKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.HeroImageZoomKey
import com.maloy.muzza.constants.LanguageCodeToName
import com.maloy.muzza.constants.PlayerHeroEnabledKey
import com.maloy.muzza.constants.SavedAtmospheresKey
import com.maloy.muzza.constants.SelectedThemeColorKey
import com.maloy.muzza.extensions.toEnum
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.component.PreferenceEntry
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.component.SwitchPreference
import com.maloy.muzza.ui.halo.HaloAtmosphere
import com.maloy.muzza.ui.halo.HaloAtmospheres
import com.maloy.muzza.ui.halo.HaloBackdropPreset
import com.maloy.muzza.ui.halo.HaloHero
import com.maloy.muzza.ui.halo.HaloPaletteExtractor
import com.maloy.muzza.ui.halo.HaloOffWhite
import com.maloy.muzza.ui.halo.HaloRoseGold
import com.maloy.muzza.ui.halo.HaloWallpaper
import com.maloy.muzza.ui.halo.LocalHaloStyle
import com.maloy.muzza.ui.halo.haloColorScheme
import com.maloy.muzza.ui.utils.backToMain
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference
import kotlinx.coroutines.launch

private val HaloAccentChoices = listOf(
    HaloOffWhite,
    HaloRoseGold,
    Color(0xFFE2B165),
    Color(0xFFD5705F),
    Color(0xFF7FA9A0),
    Color(0xFF7C8FC4),
    Color(0xFFA98BC4),
    Color(0xFFC46A8E),
    Color(0xFF9FA3A6),
)

/**
 * The single place where HALO's appearance is authored. Every control here writes a preference that
 * a real surface reads: there are no decorative toggles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloPersonalizeScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = LocalSnackbarHostState.current
    val style = LocalHaloStyle.current
    val dark = isSystemInDarkTheme()

    val (preset, onPresetChange) = rememberEnumPreference(HaloPresetKey, HaloPreset.PREMIUM)
    val (heroVersion, onHeroVersionChange) = rememberPreference(HeroImageVersionKey, 0L)
    val (anchor, onAnchorChange) = rememberPreference(HeroImageAnchorKey, 0.5f)
    val (anchorX, onAnchorXChange) = rememberPreference(HeroImageAnchorXKey, 0.5f)
    val (zoom, onZoomChange) = rememberPreference(HeroImageZoomKey, 1f)
    val (blur, onBlurChange) = rememberPreference(HeroImageBlurKey, 0)
    val (brightness, onBrightnessChange) = rememberPreference(HeroImageBrightnessKey, 0.28f)
    val (scrollBlur, onScrollBlurChange) = rememberPreference(HeroImageScrollBlurKey, false)
    val (fullBleed, onFullBleedChange) = rememberPreference(HeroImageFullBleedKey, true)
    val (adaptive, onAdaptiveChange) = rememberPreference(AdaptiveAtmosphereKey, false)
    val (accentInt, onAccentChange) = rememberPreference(SelectedThemeColorKey, HaloOffWhite.toArgb())
    val (backdrop, onBackdropChange) = rememberEnumPreference(
        HaloPlayerBackdropKey,
        HaloPlayerBackdrop.HERO,
    )
    // The four built-in lights. They are the background only while no photo is set, so neither
    // the home page nor the player can open on flat black.
    // Stored as the id ("fluid"), the same string the home page and the player read.
    // One choice: the blur below the controls is on or off. A saved value above zero means on.
    val (coverBlur, onCoverBlurChange) = rememberPreference(HaloCoverBlurKey, 18f)
    val (backdropPresetId, onBackdropPresetChange) = rememberPreference(HaloBackdropPresetKey, "")
    val backdropPreset = remember(backdropPresetId) {
        HaloBackdropPreset.fromId(backdropPresetId)
    }
    // Opt-in: blur softens the photo the user just picked and costs the most on a budget device.
    val (playerBlurEnabled, onPlayerBlurEnabledChange) = rememberPreference(PlayerHeroEnabledKey, false)
    val (animations, onAnimationsChange) = rememberPreference(HaloAnimationsKey, true)
    // Card chrome, per preset. The glass numbers are shared with the header buttons, the
    // navigation bar and the player; the Premium panels are a separate, opt-in surface.
    val (glassCards, onGlassCardsChange) = rememberPreference(HaloGlassCardsKey, true)
    val (glassFill, onGlassFillChange) = rememberPreference(HaloGlassCardFillKey, 0.18f)
    val (glassCorner, onGlassCornerChange) = rememberPreference(HaloGlassCardCornerKey, 22f)
    val (glassBorder, onGlassBorderChange) = rememberPreference(HaloGlassCardBorderKey, 0.22f)
    val (premiumCards, onPremiumCardsChange) = rememberPreference(HaloPremiumCardsKey, false)
    val (premiumTint, onPremiumTintChange) = rememberPreference(HaloPremiumCardTintKey, 0.10f)
    val (savedJson, onSavedJsonChange) = rememberPreference(SavedAtmospheresKey, "")

    val savedAtmospheres = remember(savedJson) { HaloAtmospheres.decode(savedJson) }
    val activeId by rememberPreference(com.maloy.muzza.constants.ActiveAtmosphereKey, "")

    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<HaloAtmosphere?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<HaloAtmosphere?>(null) }
    var showResetDialog by remember { mutableStateOf(false) }
    // The fine controls stay closed until the listener asks for them.
    var advancedOpen by remember { mutableStateOf(false) }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val version = HaloHero.import(context, uri)
            if (version == null) {
                snackbar.showSnackbar("That image could not be opened")
                return@launch
            }
            onHeroVersionChange(version)
            onAnchorChange(0.5f)
            onAnchorXChange(0.5f)
            onZoomChange(1f)
            snackbar.showSnackbar("Wallpaper updated")
        }
    }

    // Adaptive atmosphere analyses the wallpaper once per image, off the main thread.
    LaunchedEffect(adaptive, heroVersion) {
        if (!adaptive || heroVersion <= 0L) return@LaunchedEffect
        val file = HaloHero.fileFor(context, heroVersion) ?: return@LaunchedEffect
        HaloPaletteExtractor.extract(context, file, "hero-$heroVersion")
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save current look") },
            text = {
                Column {
                    Text(
                        "Stores your wallpaper, preset, colours, blur and motion as one Atmosphere.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = saveName,
                        onValueChange = { saveName = it },
                        singleLine = true,
                        label = { Text("Name") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = saveName.ifBlank { "My Atmosphere" }
                    showSaveDialog = false
                    saveName = ""
                    scope.launch {
                        HaloAtmospheres.saveCurrent(context, name)
                        onSavedJsonChange(HaloAtmospheres.saved(context).let(HaloAtmospheres::encode))
                        snackbar.showSnackbar("Saved \"$name\"")
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            },
        )
    }

    renaming?.let { atmosphere ->
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename Atmosphere") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Name") },
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = atmosphere
                    val name = renameText
                    renaming = null
                    scope.launch {
                        HaloAtmospheres.rename(context, target.id, name)
                        onSavedJsonChange(HaloAtmospheres.encode(HaloAtmospheres.saved(context)))
                    }
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("Cancel") }
            },
        )
    }

    deleting?.let { atmosphere ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete Atmosphere") },
            text = { Text("\"${atmosphere.name}\" will be removed. Your wallpaper stays on this device.") },
            confirmButton = {
                TextButton(onClick = {
                    val target = atmosphere
                    deleting = null
                    scope.launch {
                        HaloAtmospheres.delete(context, target.id)
                        onSavedJsonChange(HaloAtmospheres.encode(HaloAtmospheres.saved(context)))
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancel") }
            },
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset appearance?") },
            text = { Text("Restores the default HALO look and removes the custom wallpaper. Saved Atmospheres are kept.") },
            confirmButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    scope.launch {
                        HaloAtmospheres.reset(context)
                        snackbar.showSnackbar("Appearance reset")
                    }
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            },
        )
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
    ) {
        Spacer(
            Modifier.windowInsetsPadding(
                LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Top)
            )
        )

        PreferenceGroupTitle(title = "Your look")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HaloPreset.entries.forEach { option ->
                PresetCard(
                    modifier = Modifier.weight(1f),
                    preset = option,
                    accent = Color(accentInt),
                    dark = dark,
                    selected = option == preset,
                    onClick = { onPresetChange(option) },
                )
            }
        }

        Text(
            text = presetDescription(preset),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
        )

        PreferenceGroupTitle(title = "Background")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(style.cardRadius))
                .height(170.dp)
                .clickable { pickImage.launch("image/*") },
        ) {
            HaloWallpaper(
                modifier = Modifier.fillMaxWidth().height(170.dp),
                version = heroVersion,
                anchor = anchor,
                anchorX = anchorX,
                zoom = zoom,
                blurRadius = blur.dp,
                darkness = brightness,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "HALO",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 5.sp,
                    )
                    Text(
                        text = if (heroVersion > 0L) "Tap to replace" else "Tap to choose a photo",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextButton(onClick = { pickImage.launch("image/*") }) {
                Text(if (heroVersion > 0L) "Change photo" else "Choose photo")
            }
            if (heroVersion > 0L) {
                TextButton(onClick = {
                    scope.launch {
                        HaloHero.deleteAll(context)
                        onHeroVersionChange(0L)
                        snackbar.showSnackbar("Photo removed")
                    }
                }) {
                    Text("Remove")
                }
            }
        }

        // Advanced: closed by default. A new listener never has to read it; every fine control
        // sits one tap down instead of in the middle of the page.
        PreferenceEntry(
            title = { Text("Advanced") },
            description = if (advancedOpen) {
                "Photo, colours and cards · tap to close"
            } else {
                "Photo, colours and cards · tap to open"
            },
            icon = { Icon(painterResource(R.drawable.tune), null) },
            onClick = { advancedOpen = !advancedOpen },
        )

        if (advancedOpen) {
            PreferenceGroupTitle(title = "Photo")

            HaloSliderRow(
                label = "Up / down",
                value = anchor,
                valueText = when {
                    anchor < 0.4f -> "Top"
                    anchor > 0.6f -> "Bottom"
                    else -> "Centre"
                },
                range = 0f..1f,
                onValueChange = onAnchorChange,
                enabled = heroVersion > 0L,
            )

            HaloSliderRow(
                label = "Left / right",
                value = anchorX,
                valueText = when {
                    anchorX < 0.4f -> "Left"
                    anchorX > 0.6f -> "Right"
                    else -> "Centre"
                },
                range = 0f..1f,
                onValueChange = onAnchorXChange,
                enabled = heroVersion > 0L,
            )

            HaloSliderRow(
                label = "Zoom",
                value = zoom,
                valueText = "${(zoom * 100).toInt()}%",
                range = 1f..2f,
                onValueChange = onZoomChange,
                enabled = heroVersion > 0L,
            )

            HaloSliderRow(
                label = "Blur amount",
                value = blur.toFloat(),
                valueText = "${blur}dp",
                range = 0f..40f,
                steps = 39,
                onValueChange = { onBlurChange(it.toInt()) },
                enabled = heroVersion > 0L,
            )

            HaloSliderRow(
                label = "Brightness",
                value = brightness,
                valueText = "${(brightness * 100).toInt()}% dim",
                range = 0f..0.7f,
                onValueChange = onBrightnessChange,
                enabled = heroVersion > 0L,
            )

            SwitchPreference(
                title = { Text("Soften on scroll") },
                description = "Blur the photo as it leaves the top of the home feed",
                icon = { Icon(painterResource(R.drawable.gradient), null) },
                checked = scrollBlur,
                onCheckedChange = onScrollBlurChange,
            )

            SwitchPreference(
                title = { Text("Keep the photo below the greeting") },
                description = if (fullBleed) {
                    "The photo keeps going behind the rows under a soft dark veil"
                } else {
                    "The photo fades into the page colour below the greeting"
                },
                icon = { Icon(painterResource(R.drawable.image), null) },
                checked = fullBleed,
                onCheckedChange = onFullBleedChange,
                isEnabled = heroVersion > 0L,
            )

            when (preset) {
                HaloPreset.GLASS -> {
                    PreferenceGroupTitle(title = "Glass cards")
                    SwitchPreference(
                        title = { Text("Glass cards") },
                        description = if (glassCards) {
                            "Frosted panels behind the shelves and the buttons"
                        } else {
                            "Off: covers sit straight on the photo without a panel"
                        },
                        icon = { Icon(painterResource(R.drawable.gradient), null) },
                        checked = glassCards,
                        onCheckedChange = onGlassCardsChange,
                    )
                    HaloSliderRow(
                        label = "How frosted",
                        value = glassFill,
                        valueText = "${(glassFill * 100).toInt()}%",
                        range = 0f..0.5f,
                        onValueChange = onGlassFillChange,
                        enabled = glassCards,
                    )
                    HaloSliderRow(
                        label = "Card corners",
                        value = glassCorner,
                        valueText = "${glassCorner.toInt()}dp",
                        range = 8f..34f,
                        steps = 25,
                        onValueChange = onGlassCornerChange,
                        enabled = glassCards,
                    )
                    HaloSliderRow(
                        label = "Border",
                        value = glassBorder,
                        valueText = "${(glassBorder * 100).toInt()}%",
                        range = 0f..0.5f,
                        onValueChange = onGlassBorderChange,
                        enabled = glassCards,
                    )
                }

                HaloPreset.PREMIUM -> {
                    PreferenceGroupTitle(title = "Printed cards")
                    SwitchPreference(
                        title = { Text("Printed cards") },
                        description = if (premiumCards) {
                            "Warm sheets with an accent line, not frosted glass"
                        } else {
                            "Off by default. Turn on for printed cards behind the shelves"
                        },
                        icon = { Icon(painterResource(R.drawable.gradient), null) },
                        checked = premiumCards,
                        onCheckedChange = onPremiumCardsChange,
                    )
                    HaloSliderRow(
                        label = "Accent line",
                        value = premiumTint,
                        valueText = "${(premiumTint * 100).toInt()}%",
                        range = 0.04f..0.30f,
                        onValueChange = onPremiumTintChange,
                        enabled = premiumCards,
                    )
                }

                else -> Unit
            }

            PreferenceGroupTitle(title = "Colours")

            SwitchPreference(
                title = { Text("Colours follow the photo") },
                description = "Picks a palette from the photo and keeps the text readable",
                icon = { Icon(painterResource(R.drawable.palette), null) },
                checked = adaptive,
                onCheckedChange = onAdaptiveChange,
                isEnabled = heroVersion > 0L,
            )

            if (!adaptive) {
                Text(
                    text = "Accent colour",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HaloAccentChoices.forEach { choice ->
                        val selected = choice.toArgb() == accentInt
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(choice)
                                .then(
                                    if (selected) Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape,
                                    ) else Modifier
                                )
                                .clickable { onAccentChange(choice.toArgb()) }
                        )
                    }
                }
            }
        }

        // What the player draws behind its controls.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HaloBackdropChip(
                    label = "Wallpaper",
                    selected = backdrop == HaloPlayerBackdrop.HERO,
                    onClick = { onBackdropChange(HaloPlayerBackdrop.HERO) },
                    modifier = Modifier.weight(1f),
                )
                HaloBackdropChip(
                    label = "Cover",
                    selected = backdrop == HaloPlayerBackdrop.COVER,
                    onClick = { onBackdropChange(HaloPlayerBackdrop.COVER) },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HaloBackdropChip(
                    label = "Artwork",
                    selected = backdrop == HaloPlayerBackdrop.ARTWORK,
                    onClick = { onBackdropChange(HaloPlayerBackdrop.ARTWORK) },
                    modifier = Modifier.weight(1f),
                )
                HaloBackdropChip(
                    label = "Solid",
                    selected = backdrop == HaloPlayerBackdrop.SOLID,
                    onClick = { onBackdropChange(HaloPlayerBackdrop.SOLID) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (backdrop == HaloPlayerBackdrop.COVER) {
            SwitchPreference(
                title = { Text("Blur below the controls") },
                description = if (coverBlur > 0f) {
                    "Sharp at the top, softer under the music controls"
                } else {
                    "Off: the whole photo is sharp, with a light dark at the bottom"
                },
                icon = { Icon(painterResource(R.drawable.image), null) },
                checked = coverBlur > 0f,
                onCheckedChange = { on -> onCoverBlurChange(if (on) 18f else 0f) },
            )
        }

        SwitchPreference(
            title = { Text("Blur the player background") },
            description = "Off keeps your photo sharp behind the controls",
            icon = { Icon(painterResource(R.drawable.image), null) },
            checked = playerBlurEnabled,
            onCheckedChange = onPlayerBlurEnabledChange,
            isEnabled = heroVersion > 0L && backdrop != HaloPlayerBackdrop.SOLID,
        )

        // The built-in light, drawn while no photo is set.
        HaloBackdropPreset.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEach { option ->
                    HaloBackdropPresetCard(
                        option = option,
                        selected = option == backdropPreset,
                        onClick = { onBackdropPresetChange(option.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        Text(
            text = if (heroVersion > 0L) {
                "Your photo is set, so the player uses it instead of this light."
            } else {
                backdropPreset.description
            },
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
        )

        PreferenceGroupTitle(title = "Motion")

        SwitchPreference(
            title = { Text("Animations") },
            description = "Turn off for a calmer, lower-motion interface",
            icon = { Icon(painterResource(R.drawable.play), null) },
            checked = animations,
            onCheckedChange = onAnimationsChange,
        )

        PreferenceEntry(
            title = { Text("Gestures") },
            description = "Swipe, double tap and lyrics tap live in Playback › Player and audio",
            icon = { Icon(painterResource(R.drawable.swipe), null) },
            onClick = { navController.navigate("settings/player") },
        )

        PreferenceGroupTitle(title = "Saved looks")

        Text(
            text = "A saved look keeps the photo, preset, colours and motion together.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp),
        )

        PreferenceEntry(
            title = { Text("Save this look") },
            description = "Store the settings you see now",
            icon = { Icon(painterResource(R.drawable.bookmark), null) },
            onClick = {
                saveName = defaultAtmosphereName(preset, savedAtmospheres.size)
                showSaveDialog = true
            },
        )

        (HaloAtmospheres.starters() + savedAtmospheres).forEach { atmosphere ->
            AtmosphereRow(
                atmosphere = atmosphere,
                active = atmosphere.id == activeId,
                onApply = {
                    scope.launch {
                        HaloAtmospheres.apply(context, atmosphere)
                        snackbar.showSnackbar("${atmosphere.name} applied")
                    }
                },
                onRename = if (atmosphere.builtIn) null else {
                    {
                        renaming = atmosphere
                        renameText = atmosphere.name
                    }
                },
                onDelete = if (atmosphere.builtIn) null else { { deleting = atmosphere } },
            )
        }

        PreferenceGroupTitle(title = "Reset")

        PreferenceEntry(
            title = { Text("Reset appearance") },
            description = "Back to the default HALO look",
            icon = { Icon(painterResource(R.drawable.restore), null) },
            onClick = { showResetDialog = true },
        )

        Spacer(Modifier.height(28.dp))

        Text(
            text = "Made by VISHRANTH",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }

    HaloTopAppBar(
        title = { Text("Personalize") },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun PresetCard(
    preset: HaloPreset,
    accent: Color,
    dark: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = remember(preset, accent, dark) { haloColorScheme(preset, accent, dark) }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(5.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.85f)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(scheme.surfaceContainerHigh, scheme.background)
                    )
                )
                .padding(8.dp),
            contentAlignment = Alignment.BottomStart,
        ) {
            Column {
                Box(
                    Modifier
                        .size(width = 26.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(scheme.primary)
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    Modifier
                        .size(width = 34.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(scheme.onSurface.copy(alpha = 0.45f))
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier
                        .size(width = 20.dp, height = 3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(scheme.onSurface.copy(alpha = 0.28f))
                )
            }
        }
        Text(
            text = presetLabel(preset),
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp),
        )
    }
}

@Composable
private fun HaloBackdropChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HaloChip(label = label, selected = selected, onClick = onClick, modifier = modifier)
}

/** One built-in light: a real preview of the gradient, its name and a tick when it is chosen. */
@Composable
private fun HaloBackdropPresetCard(
    option: HaloBackdropPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
                shape = RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(9.dp)),
        ) {
            drawRect(Brush.linearGradient(option.swatch))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = option.label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
        if (option.gyro) {
            Text(
                text = "Follows the phone",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HaloSliderRow(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    enabled: Boolean = true,
    steps: Int = 0,
) {
    // The slider owns its own value while the finger is down and only writes the preference on
    // release. Writing on every drag frame meant a DataStore edit (and a full recomposition of
    // this screen) dozens of times a second, which is what made these controls feel sticky.
    var local by remember(value) { mutableStateOf(value) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (enabled) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HaloSlider(
            value = local.coerceIn(range.start, range.endInclusive),
            onValueChange = { local = it },
            onValueChangeFinished = { onValueChange(local) },
            valueRange = range,
            steps = steps,
            enabled = enabled,
        )
    }
}

@Composable
private fun AtmosphereRow(
    atmosphere: HaloAtmosphere,
    active: Boolean,
    onApply: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
) {
    val scheme = remember(atmosphere.preset, atmosphere.accent) {
        haloColorScheme(atmosphere.preset, Color(atmosphere.accent), true)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else MaterialTheme.colorScheme.surfaceContainer
            )
            .clickable(onClick = onApply)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.linearGradient(
                        listOf(scheme.primary, scheme.surfaceContainerHighest)
                    )
                )
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = atmosphere.name,
                    style = MaterialTheme.typography.titleMedium,
                )
                if (active) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Text(
                text = buildString {
                    append(presetLabel(atmosphere.preset))
                    if (atmosphere.hasWallpaper) append(" · wallpaper")
                    if (atmosphere.adaptive) append(" · adaptive")
                    if (!atmosphere.animations) append(" · calm")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (onRename != null) {
            IconButton(onClick = onRename, onLongClick = {}) {
                Icon(
                    painterResource(R.drawable.edit),
                    contentDescription = "Rename",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, onLongClick = {}) {
                Icon(
                    painterResource(R.drawable.delete),
                    contentDescription = "Delete",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun presetLabel(preset: HaloPreset): String = when (preset) {
    HaloPreset.GLASS -> "Glass"
    HaloPreset.IMMERSIVE -> "Immersive"
    HaloPreset.AMOLED -> "AMOLED"
    HaloPreset.PREMIUM -> "Premium"
}

// Each preset is a different design, not a recolour: proportions, corners, type and chrome move.
private fun presetDescription(preset: HaloPreset): String = when (preset) {
    HaloPreset.GLASS ->
        "Frosted and layered: soft 22dp corners, hairline edges, a tall photo and quietly " +
            "weighted type with filled filter pills."
    HaloPreset.IMMERSIVE ->
        "The photo is the app: three quarters of the screen, no chrome rings, flat borderless " +
            "cards, tight bold type and outlined pills that stay out of the image."
    HaloPreset.AMOLED ->
        "True black and dense: near-square corners, the tightest spacing, tiny uppercase " +
            "micro-labels, a compact photo band and the most battery saved."
    HaloPreset.PREMIUM ->
        "Warm editorial: wide 20dp margins, hairline rules, generously tracked uppercase " +
            "section labels, generous spacing and plain underlined filters."
}


private fun defaultAtmosphereName(preset: HaloPreset, count: Int): String =
    "${presetLabel(preset)} ${count + 1}"
