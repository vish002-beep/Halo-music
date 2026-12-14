package com.maloy.muzza.constants

import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey

/**
 * Preferences for HALO WRAP.
 *
 * All keys are additive, so nothing the listener already saved changes. The keys are split into
 * two groups on purpose:
 *
 *  - `Wrap*` keys describe the real annual feature. They stay in the app for production.
 *  - `WrapTest*` keys belong to the developer preview and must be easy to delete before the
 *    annual launch. The real keys are never written while the preview is open.
 */
object HaloWrap {
    /** The edition currently offered, e.g. 2026. Zero means no edition is published yet. */
    val PublishedEditionKey = intPreferencesKey("halo_wrap_published_edition")

    /**
     * The edition whose creator letter was already shown automatically. The letter is a one-time
     * greeting, so this stops it from interrupting the listener every time they open the app.
     */
    val LetterSeenEditionKey = intPreferencesKey("halo_wrap_letter_seen_edition")

    /** CSV of editions the listener finished, so the archive can tick them off. */
    val CompletedEditionsKey = stringPreferencesKey("halo_wrap_completed_editions")

    /** True when the sample statistics were used because the real year was empty. */
    val PreviewUsedDemoKey = booleanPreferencesKey("halo_wrap_preview_used_demo")

    /** Set when the developer preview has been opened at least once. */
    val TestOpenedKey = booleanPreferencesKey("halo_wrap_test_opened")
}
