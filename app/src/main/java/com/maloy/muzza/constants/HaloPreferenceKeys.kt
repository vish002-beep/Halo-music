package com.maloy.muzza.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * HALO personalization. All keys are additive: nothing existing is renamed or removed so
 * preferences written by Muzza keep working after the rebrand.
 */
enum class HaloPreset {
    GLASS,
    IMMERSIVE,
    AMOLED,
    PREMIUM,
}

/** Coarse tiers keep the UI honest on low-end devices (blur is expensive below API 31). */
enum class HaloBlur {
    NONE,
    SUBTLE,
    STRONG,
}

val HaloPresetKey = stringPreferencesKey("halo_preset")

// Hero image
val HeroImageVersionKey = longPreferencesKey("halo_hero_version")
val HeroImageAnchorKey = floatPreferencesKey("halo_hero_anchor")
val HeroImageAnchorXKey = floatPreferencesKey("halo_hero_anchor_x")
val HeroImageZoomKey = floatPreferencesKey("halo_hero_zoom")
val HeroImageBlurKey = intPreferencesKey("halo_hero_blur")
val HeroImageBrightnessKey = floatPreferencesKey("halo_hero_brightness")
val HeroImageScrollBlurKey = booleanPreferencesKey("halo_hero_scroll_blur")

/**
 * Keep the wallpaper running behind the feed instead of fading it into the page colour below the
 * greeting. On by default: the photo is the screen, not a banner with a hard black floor.
 */
val HeroImageFullBleedKey = booleanPreferencesKey("halo_hero_full_bleed")

// Adaptive atmosphere (palette extracted from the hero image)
val AdaptiveAtmosphereKey = booleanPreferencesKey("halo_adaptive_atmosphere")
val AdaptiveSeedKey = intPreferencesKey("halo_adaptive_seed")
val AdaptiveSeedSourceKey = stringPreferencesKey("halo_adaptive_source")

// Player surface
val PlayerHeroEnabledKey = booleanPreferencesKey("halo_player_hero")
val PlayerHeroBlurKey = intPreferencesKey("halo_player_blur")
val PlayerHeroDarknessKey = floatPreferencesKey("halo_player_darkness")

// Motion and gestures
val HaloAnimationsKey = booleanPreferencesKey("halo_animations")
val HaloGesturesKey = booleanPreferencesKey("halo_gestures")
val HaloSwipeTrackKey = booleanPreferencesKey("halo_gesture_swipe_track")
val HaloDoubleTapLikeKey = booleanPreferencesKey("halo_gesture_double_tap_like")
val HaloTapLyricsSeekKey = booleanPreferencesKey("halo_gesture_tap_lyrics_seek")

// Frosted suggestion cards (Glass preset)
val HaloGlassCardFillKey = floatPreferencesKey("halo_glass_card_fill")
val HaloGlassCardCornerKey = floatPreferencesKey("halo_glass_card_corner")
val HaloGlassCardBorderKey = floatPreferencesKey("halo_glass_card_border")

/** Glass chrome on the shelves. On by default: it is the preset's own look. */
val HaloGlassCardsKey = booleanPreferencesKey("halo_glass_cards")

/**
 * Warm editorial panels behind the shelves in the Premium preset. Off by default — the preset
 * already stands on its spacing and rules, and the panels are an opt-in extra.
 */
val HaloPremiumCardsKey = booleanPreferencesKey("halo_premium_cards")
val HaloPremiumCardTintKey = floatPreferencesKey("halo_premium_card_tint")

/** One-shot flag: an install that never chose a preset moves to the Premium default once. */
val HaloPremiumDefaultAppliedKey = booleanPreferencesKey("halo_premium_default_applied")

// Saved atmospheres
val SavedAtmospheresKey = stringPreferencesKey("halo_saved_atmospheres")
val ActiveAtmosphereKey = stringPreferencesKey("halo_active_atmosphere")

/** Which surface the expanded player draws behind its controls. */
enum class HaloPlayerBackdrop {
    HERO,
    ARTWORK,

    /** The artwork as one full-surface photo, dimmed at the edges. */
    COVER,
    SOLID,
}

val HaloPlayerBackdropKey = stringPreferencesKey("halo_player_backdrop")

/**
 * The light HALO paints when the listener has not chosen a photo: one of the four built-in
 * backgrounds. It dresses the home page and the player, so neither opens on flat black.
 */
val HaloBackdropPresetKey = stringPreferencesKey("halo_backdrop_preset")

/**
 * How the Cover backdrop is drawn. The picture is the whole surface, and the cover in the middle
 * of the player steps aside; these choices change only how soft the photo is.
 */
enum class HaloCoverStyle {
    /** Clear at the top, softly blurred towards the bottom, with no hard edge. */
    SharpTop,

    /** One soft photo all over. */
    Soft,

    /** One deep blur, quiet enough to carry white text anywhere. */
    Deep,
}

val HaloCoverStyleKey = stringPreferencesKey("halo_cover_style")

/** How many dp the lower part of the Cover photo is blurred by. */
val HaloCoverBlurKey = floatPreferencesKey("halo_cover_blur")

/**
 * One-shot flag: the short hint that points at the Personalize button on Home is shown once,
 * on the first launch after install.
 */
val HaloPersonalizeTipKey = booleanPreferencesKey("halo_personalize_tip_seen")

/** True once the first-open look picker was answered or skipped. */
val HaloLookPickedKey = booleanPreferencesKey("halo_look_picked")
