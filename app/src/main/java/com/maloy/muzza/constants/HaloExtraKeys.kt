package com.maloy.muzza.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Preferences for the HALO additions that do not belong to an existing settings group: which
 * shelves Home shows and in what order, the extra language shelf, the widget's look, the
 * equalizer's curves and the lyrics timing.
 */
object HaloExtra {
    /** CSV of shelf keys the listener switched off. */
    val HomeShelvesHiddenKey = stringPreferencesKey("haloHomeShelvesHidden")

    /** CSV of shelf keys, first one drawn highest. */
    val HomeShelvesOrderKey = stringPreferencesKey("haloHomeShelvesOrder")

    /** Language code for the "alongside Kannada" shelf, e.g. "hi", "ta". */
    val HomeLanguageKey = stringPreferencesKey("haloHomeLanguage")

    /** Whether the extra language shelf is drawn at all. */
    val HomeLanguageEnabledKey = booleanPreferencesKey("haloHomeLanguageEnabled")

    /** DARK, LIGHT, TRANSPARENT or ROSE. */
    val WidgetBackgroundKey = stringPreferencesKey("haloWidgetBackground")

    /** ROSE, GOLD, MINT, SKY, WHITE. */
    val WidgetAccentKey = stringPreferencesKey("haloWidgetAccent")

    /** Hides shuffle/like and the time labels for a quieter widget. */
    val WidgetMinimalKey = booleanPreferencesKey("haloWidgetMinimal")

    /** Shows the thin progress bar and its two timestamps. */
    val WidgetProgressKey = booleanPreferencesKey("haloWidgetProgress")

    val EqualizerEnabledKey = booleanPreferencesKey("haloEqualizerEnabled")

    /** Index into the device's presets, or -1 when the bands are custom. */
    val EqualizerPresetKey = intPreferencesKey("haloEqualizerPreset")

    /** CSV of band levels in millibels, one per band. */
    val EqualizerLevelsKey = stringPreferencesKey("haloEqualizerLevels")

    /** Bass boost strength, 0..1000. */
    val EqualizerBassKey = intPreferencesKey("haloEqualizerBass")

    /** Lyrics timing correction in milliseconds; positive makes lyrics later. */
    val LyricsOffsetKey = intPreferencesKey("haloLyricsOffset")

    /** Smooth lift/fade of the line being sung. */
    val LyricsAnimationKey = booleanPreferencesKey("haloLyricsAnimation")

    /** The app-wide showcase motion layer. Off by default; see ui/halo/ManiacMode.kt. */
    val ManiacModeKey = booleanPreferencesKey("haloManiacMode")

    /** Multi-layer gyroscope/touch parallax on the full player. Off by default. */
    val SpatialPlayerKey = booleanPreferencesKey("haloSpatialPlayer")

    /**
     * Ceiling of the player artwork's lean, in degrees (10..35). 20 is the default; the sensor is
     * not made faster by a bigger range, only the travel to the ceiling gets longer.
     */
    val TiltRangeKey = intPreferencesKey("haloTiltRange")

    /** The playlist id last added to; the add-to-playlist picker shows it first. */
    val LastPlaylistKey = stringPreferencesKey("haloLastAddToPlaylist")

    /** Double-tap the back of the phone to start a playlist. Off by default. */
    val BackTapQuickPlayKey = booleanPreferencesKey("haloBackTapQuickPlay")

    /** "@liked", "@local" or "pl:<playlistId>". Empty until the listener picks one. */
    val BackTapPlaylistKey = stringPreferencesKey("haloBackTapPlaylist")

    /** LOW, MEDIUM or HIGH. */
    val BackTapSensitivityKey = stringPreferencesKey("haloBackTapSensitivity")

    /** ALWAYS, PAUSED or ASK: what a back tap does when a song is already playing. */
    val BackTapWhilePlayingKey = stringPreferencesKey("haloBackTapWhilePlaying")
}
