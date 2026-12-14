package com.maloy.muzza.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The three smart mixes, computed from the listen history the app already keeps.
 *
 * Nothing here talks to the network: a mix is a query over the library, so it opens instantly and
 * still works offline.
 */
@HiltViewModel
class SmartMixViewModel @Inject constructor(
    private val database: MusicDatabase,
) : ViewModel() {

    val forgottenFavorites: StateFlow<List<Song>> = database.forgottenFavorites()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val neverPlayed: StateFlow<List<Song>> = database.neverPlayedSongs()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val sameMood: StateFlow<List<Song>> = database.sameMoodSongs(
        since = System.currentTimeMillis() - MONTH_MS,
        recentSince = System.currentTimeMillis() - WEEK_MS,
    ).stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun songsFor(kind: String): StateFlow<List<Song>> = when (kind) {
        SmartMix.FORGOTTEN -> forgottenFavorites
        SmartMix.NEVER_PLAYED -> neverPlayed
        else -> sameMood
    }

    companion object {
        private const val DAY_MS = 86_400_000L
        private const val WEEK_MS = 7 * DAY_MS
        private const val MONTH_MS = 30 * DAY_MS
    }
}

/** The ids used in the route, the settings list and the screen's copy. */
object SmartMix {
    const val FORGOTTEN = "forgotten"
    const val NEVER_PLAYED = "never_played"
    const val SAME_MOOD = "same_mood"

    val all = listOf(FORGOTTEN, NEVER_PLAYED, SAME_MOOD)

    fun title(kind: String): String = when (kind) {
        NEVER_PLAYED -> "Recently added, never played"
        SAME_MOOD -> "Same mood"
        else -> "Forgotten favourites"
    }

    fun subtitle(kind: String): String = when (kind) {
        NEVER_PLAYED -> "In your library, but you have not played these once yet"
        SAME_MOOD -> "More from the artists you have had on repeat this month"
        else -> "Songs you used to love and have stopped playing"
    }
}
