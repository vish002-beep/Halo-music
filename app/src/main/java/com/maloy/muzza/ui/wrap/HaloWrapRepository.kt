package com.maloy.muzza.ui.wrap

import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.Event
import com.maloy.muzza.db.entities.Song
import java.time.LocalDateTime
import java.time.ZoneOffset
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Builds one yearly recap from the `event` table the player already writes.
 *
 * Two rules keep the numbers honest:
 *  1. The year has a hard start and a hard end, so an edition opened later never grows.
 *  2. When the year has no counted plays the recap says so. It does not invent listening.
 *
 * No new table is needed for a first recap: `event` already holds one row per meaningful play,
 * with the song, the time and how long the listener stayed. Phase 2 will store the true listened
 * duration, because the row currently keeps the player position instead.
 */
@Singleton
class HaloWrapRepository @Inject constructor(
    private val database: MusicDatabase,
) {

    suspend fun load(edition: Int, useDemo: Boolean): WrapStats = withContext(Dispatchers.IO) {
        val from = startOfYear(edition)
        val to = startOfYear(edition + 1)

        if (useDemo) return@withContext demoStats(edition)

        val events = database.wrapEvents(from, to)
        if (events.isEmpty()) return@withContext demoStats(edition, fallback = true)

        val playTime = database.wrapPlayTime(from, to)
        val plays = database.wrapPlayCount(from, to)
        val distinctSongs = database.wrapDistinctSongs(from, to)
        val distinctArtists = database.wrapDistinctArtists(from, to)

        // The per-song totals decide the winners, so the top songs are the only ones that need
        // their title, artist and artwork loaded. Albums and artists are summed from those rows.
        val totals = events
            .groupBy { it.songId }
            .mapValues { (_, rows) -> rows.sumOf { it.playTime } to rows.size }

        val rankedIds = totals.entries
            .sortedByDescending { it.value.first }
            .take(TOP_SONG_LIMIT)
            .map { it.key }

        val songs = loadSongs(rankedIds).associateBy { it.id }

        val soundtrack = rankedIds.mapNotNull { id ->
            val song = songs[id] ?: return@mapNotNull null
            val (time, count) = totals[id] ?: return@mapNotNull null
            WrapSong(
                id = id,
                title = song.song.title,
                artist = song.artists.joinToString(", ") { it.name }.ifBlank { null },
                artworkUrl = song.song.thumbnailUrl ?: song.album?.thumbnailUrl,
                playTimeMs = time,
                plays = count,
            )
        }.take(SOUNDTRACK_LIMIT)

        val topSong = soundtrack.firstOrNull()

        // Split a play between its artists so a duet does not count twice.
        val artistTime = mutableMapOf<String, Long>()
        val artistPlays = mutableMapOf<String, Int>()
        val artistName = mutableMapOf<String, String>()
        val artistImage = mutableMapOf<String, String?>()

        events.forEach { event ->
            val song = songs[event.songId] ?: return@forEach
            val share = if (song.artists.isEmpty()) 1 else song.artists.size
            song.artists.forEach { artist ->
                artistName[artist.id] = artist.name
                artistImage[artist.id] = artist.thumbnailUrl
                artistTime[artist.id] = (artistTime[artist.id] ?: 0L) + event.playTime / share
                artistPlays[artist.id] = (artistPlays[artist.id] ?: 0) + 1
            }
        }

        val topArtistId = artistTime.maxByOrNull { it.value }?.key

        val albumTime = mutableMapOf<String, Long>()
        val albumPlays = mutableMapOf<String, Int>()
        val albumTitle = mutableMapOf<String, String>()
        val albumImage = mutableMapOf<String, String?>()
        val albumArtist = mutableMapOf<String, String?>()

        events.forEach { event ->
            val song = songs[event.songId] ?: return@forEach
            val album = song.album ?: return@forEach
            albumTitle[album.id] = album.title
            albumImage[album.id] = album.thumbnailUrl ?: song.song.thumbnailUrl
            albumArtist[album.id] = song.artists.firstOrNull()?.name
            albumTime[album.id] = (albumTime[album.id] ?: 0L) + event.playTime
            albumPlays[album.id] = (albumPlays[album.id] ?: 0) + 1
        }

        val topAlbumId = albumTime.maxByOrNull { it.value }?.key

        // The listening age comes from the release year HALO already stores on each album, and
        // each play counts for as long as it lasted. The year can sit on a song outside the top
        // list, so the most-played songs of the whole year are loaded as well. One song with a
        // known year is enough to claim an age; without any known year there is no age to claim.
        val yearIds = events
            .groupBy { it.songId }
            .mapValues { (_, rows) -> rows.sumOf { it.playTime } }
            .entries
            .sortedByDescending { it.value }
            .map { it.key }
            .take(YEAR_SONG_LIMIT)

        val yearPool = if (yearIds.any { it !in songs }) {
            songs + loadSongs(yearIds.filter { it !in songs }).associateBy { it.id }
        } else {
            songs
        }

        var yearWeight = 0L
        var yearSum = 0.0
        val yearSongs = mutableSetOf<String>()
        events.forEach { event ->
            val song = yearPool[event.songId] ?: return@forEach
            val year = song.album?.year ?: return@forEach
            if (year < 1900 || year > edition) return@forEach
            yearWeight += event.playTime
            yearSum += event.playTime.toDouble() * year
            yearSongs.add(event.songId)
        }
        val listeningYear = if (yearWeight > 0L && yearSongs.isNotEmpty()) {
            Math.round(yearSum / yearWeight).toInt()
        } else {
            null
        }
        val listeningAge = listeningYear?.let { (edition - it).coerceAtLeast(0) }

        WrapStats(
            edition = edition,
            isDemo = false,
            totalPlayTimeMs = playTime,
            totalPlays = plays,
            distinctSongs = distinctSongs,
            distinctArtists = distinctArtists,
            topSong = topSong,
            topArtistName = topArtistId?.let { artistName[it] },
            topArtistImageUrl = topArtistId?.let { artistImage[it] },
            topArtistPlays = topArtistId?.let { artistPlays[it] } ?: 0,
            topAlbumTitle = topAlbumId?.let { albumTitle[it] },
            topAlbumArtist = topAlbumId?.let { albumArtist[it] },
            topAlbumImageUrl = topAlbumId?.let { albumImage[it] },
            topAlbumPlays = topAlbumId?.let { albumPlays[it] } ?: 0,
            months = monthsOf(events),
            personality = personalityOf(events, distinctSongs),
            soundtrack = soundtrack,
            trackingSince = events.minOfOrNull { it.timestamp },
            listeningAge = listeningAge,
            listeningYear = listeningYear,
        )
    }

    /** How many plays the year has, used to decide whether a recap is worth offering. */
    suspend fun playCount(edition: Int): Int = withContext(Dispatchers.IO) {
        database.wrapPlayCount(startOfYear(edition), startOfYear(edition + 1))
    }

    private suspend fun loadSongs(ids: List<String>): List<Song> =
        ids.chunked(500).flatMap { chunk -> database.getSongsByIds(chunk) }

    private fun monthsOf(events: List<Event>): List<WrapMonth> =
        (1..12).map { month ->
            val rows = events.filter { it.timestamp.monthValue == month }
            WrapMonth(
                month = month,
                playTimeMs = rows.sumOf { it.playTime },
                plays = rows.size,
            )
        }

    /**
     * A personality is only claimed when the measurement supports it. Each branch names the
     * behaviour that was actually counted.
     */
    private fun personalityOf(events: List<Event>, distinctSongs: Int): WrapPersonality {
        val plays = events.size
        if (plays == 0) return WrapPersonality("Still listening", "The year is just starting.")

        val night = events.count { it.timestamp.hour >= 22 || it.timestamp.hour < 5 }
        val nightShare = night.toFloat() / plays
        val repeatShare = if (plays == 0) 0f else 1f - distinctSongs.toFloat() / plays

        return when {
            nightShare >= 0.35f -> WrapPersonality(
                "The Night Listener",
                "Most of your music played after 10 pm."
            )

            repeatShare >= 0.55f -> WrapPersonality(
                "The Devoted Repeater",
                "You returned to the same songs again and again, on purpose."
            )

            distinctSongs >= plays * 0.75f -> WrapPersonality(
                "The Explorer",
                "Almost every play was a different song."
            )

            else -> WrapPersonality(
                "The Steady Companion",
                "A calm mix of old favourites and new finds."
            )
        }
    }

    private fun startOfYear(year: Int): Long =
        LocalDateTime.of(year, 1, 1, 0, 0)
            .toInstant(ZoneOffset.UTC)
            .toEpochMilli()

    /**
     * Sample numbers for the preview only. They are flagged with `isDemo` and the screen says so,
     * so nobody mistakes them for the listener's own year.
     */
    private fun demoStats(edition: Int, fallback: Boolean = false): WrapStats {
        val months = listOf(
            3_600_000L, 4_200_000L, 5_100_000L, 4_800_000L, 6_300_000L, 7_100_000L,
            6_400_000L, 5_900_000L, 6_800_000L, 7_600_000L, 6_100_000L, 5_200_000L,
        ).mapIndexed { index, time ->
            WrapMonth(month = index + 1, playTimeMs = time, plays = (time / 210_000L).toInt())
        }

        val soundtrack = listOf(
            "Sample Song One" to "Sample Artist",
            "Sample Song Two" to "Sample Artist",
            "Sample Song Three" to "Another Artist",
            "Sample Song Four" to "Another Artist",
            "Sample Song Five" to "Third Artist",
        ).mapIndexed { index, (title, artist) ->
            WrapSong(
                id = "demo-$index",
                title = title,
                artist = artist,
                artworkUrl = null,
                playTimeMs = 3_900_000L - index * 400_000L,
                plays = 42 - index * 5,
            )
        }

        return WrapStats(
            edition = edition,
            isDemo = true,
            totalPlayTimeMs = months.sumOf { it.playTimeMs },
            totalPlays = months.sumOf { it.plays },
            distinctSongs = 486,
            distinctArtists = 132,
            topSong = soundtrack.first(),
            topArtistName = "Sample Artist",
            topArtistImageUrl = null,
            topArtistPlays = 210,
            topAlbumTitle = "Sample Album",
            topAlbumArtist = "Sample Artist",
            topAlbumImageUrl = null,
            topAlbumPlays = 88,
            months = months,
            personality = WrapPersonality(
                "The Night Listener",
                "Most of your music played after 10 pm."
            ),
            soundtrack = soundtrack,
            trackingSince = if (fallback) null else LocalDateTime.of(edition, 1, 1, 0, 0),
            listeningAge = 24,
            listeningYear = edition - 24,
        )
    }

    private companion object {
        const val TOP_SONG_LIMIT = 200

        /** How many of the year's most-played songs may be loaded to find a release year. */
        const val YEAR_SONG_LIMIT = 400

        /**
         * The montage can cut through more than the top five, so the recap carries a few more
         * songs. The five winners are still the first five, and only those stay on screen at the
         * end of the edit.
         */
        const val SOUNDTRACK_LIMIT = 40
    }
}
