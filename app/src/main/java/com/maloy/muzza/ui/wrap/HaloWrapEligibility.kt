package com.maloy.muzza.ui.wrap

import android.content.Context
import androidx.datastore.preferences.core.edit
import com.maloy.muzza.constants.HaloWrap
import com.maloy.muzza.utils.dataStore
import java.time.LocalDate
import java.time.Month
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Decides when the yearly recap may open.
 *
 * HALO WRAP is a year-end feature. It opens from 28 December to 5 January, for the 2026 edition
 * only: before the 28th and after the 5th the offer does not exist at all, and the developer
 * preview is the only way in.
 *
 * Inside that window the recap is still offered once, and only when the listener actually
 * listened. It is never offered again after it was finished, because the finish is what freezes it.
 */
object HaloWrapEligibility {
    /** The only edition this build publishes. */
    const val WRAP_EDITION = 2026

    /** A year needs this many counted plays before a recap is worth offering. */
    const val MIN_PLAYS = 20

    /** First day the wrap opens: 28 December of the edition year. */
    private const val WINDOW_START_DAY = 28

    /** Last day the wrap opens: 5 January of the year after the edition. */
    private const val WINDOW_END_DAY = 5

    /**
     * True from 28 December 2026 up to and including 5 January 2027. Outside those days the wrap
     * is hidden: no offer, no notification, no automatic open.
     */
    fun isWindowOpen(today: LocalDate = LocalDate.now()): Boolean =
        (today.year == WRAP_EDITION && today.month == Month.DECEMBER &&
            today.dayOfMonth >= WINDOW_START_DAY) ||
            (today.year == WRAP_EDITION + 1 && today.month == Month.JANUARY &&
                today.dayOfMonth <= WINDOW_END_DAY)

    /** The edition that may be offered today. Zero means the window is closed. */
    fun offeredEdition(today: LocalDate = LocalDate.now()): Int =
        if (isWindowOpen(today)) WRAP_EDITION else 0

    /** True when this edition was not offered, not finished and not frozen yet. */
    suspend fun shouldOffer(context: Context, edition: Int): Boolean =
        withContext(Dispatchers.IO) {
            if (edition != WRAP_EDITION) return@withContext false
            if (!isWindowOpen()) return@withContext false
            if (HaloWrapSnapshots.isFrozen(context, edition)) return@withContext false

            // A damaged preference file must never crash the app on launch.
            val prefs = runCatching { context.dataStore.data.first() }.getOrNull()
                ?: return@withContext false
            val seen = prefs[HaloWrap.LetterSeenEditionKey] ?: 0
            if (seen >= edition) return@withContext false

            !completedEditions(prefs[HaloWrap.CompletedEditionsKey]).contains(edition)
        }

    /** Remembers that the recap was opened, so the listener is not interrupted twice. */
    suspend fun markOffered(context: Context, edition: Int) {
        runCatching {
            context.dataStore.edit { prefs ->
                if ((prefs[HaloWrap.LetterSeenEditionKey] ?: 0) < edition) {
                    prefs[HaloWrap.LetterSeenEditionKey] = edition
                }
            }
        }
    }

    /** Remembers that the recap was read to its end. */
    suspend fun markCompleted(context: Context, edition: Int) {
        runCatching {
            context.dataStore.edit { prefs ->
                val completed = completedEditions(prefs[HaloWrap.CompletedEditionsKey])
                completed.add(edition)
                prefs[HaloWrap.CompletedEditionsKey] = completed.joinToString(",")
                if ((prefs[HaloWrap.LetterSeenEditionKey] ?: 0) < edition) {
                    prefs[HaloWrap.LetterSeenEditionKey] = edition
                }
            }
        }
    }

    private fun completedEditions(raw: String?): MutableSet<Int> =
        raw.orEmpty()
            .split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .toMutableSet()
}
