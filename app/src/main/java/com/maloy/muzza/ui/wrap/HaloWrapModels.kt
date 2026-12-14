package com.maloy.muzza.ui.wrap

import androidx.compose.runtime.Immutable
import java.time.LocalDateTime

/** One song as the recap needs it: only what a card can actually show. */
@Immutable
data class WrapSong(
    val id: String,
    val title: String,
    val artist: String?,
    val artworkUrl: String?,
    val playTimeMs: Long,
    val plays: Int,
)

/** Listening in one calendar month, for the rhythm card. */
@Immutable
data class WrapMonth(
    val month: Int,
    val playTimeMs: Long,
    val plays: Int,
)

/**
 * A listening personality. It is derived only from what the app measured: when the music plays,
 * how often a song comes back, and how wide the catalogue is.
 */
@Immutable
data class WrapPersonality(
    val title: String,
    val line: String,
)

/**
 * Everything one recap needs, already calculated. The UI never touches the database.
 *
 * [isDemo] is true when the numbers are sample data. The screen must say so, and the poster must
 * never mix sample numbers with real listening.
 */
@Immutable
data class WrapStats(
    val edition: Int,
    val isDemo: Boolean,
    val totalPlayTimeMs: Long,
    val totalPlays: Int,
    val distinctSongs: Int,
    val distinctArtists: Int,
    val topSong: WrapSong?,
    val topArtistName: String?,
    val topArtistImageUrl: String?,
    val topArtistPlays: Int,
    val topAlbumTitle: String?,
    val topAlbumArtist: String?,
    val topAlbumImageUrl: String?,
    val topAlbumPlays: Int,
    val months: List<WrapMonth>,
    val personality: WrapPersonality?,
    val soundtrack: List<WrapSong>,
    /** Earliest counted play of the year, or null when nothing was counted. */
    val trackingSince: LocalDateTime?,
    /** Listening age from the release years of the year's songs, or null when too few are known. */
    val listeningAge: Int? = null,
    /** The average release year behind [listeningAge], or null when it is not known. */
    val listeningYear: Int? = null,
) {
    val isEmpty: Boolean
        get() = totalPlays == 0
}
