package com.maloy.muzza.utils

import com.maloy.innertube.YouTube
import com.maloy.innertube.models.SongItem
import com.maloy.innertube.models.WatchEndpoint
import com.maloy.innertube.models.filterExplicit
import com.maloy.muzza.db.MusicDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlin.random.Random

/**
 * Recommendations that come from what the listener actually played.
 *
 * The old "recommended" had no idea who was holding the phone: it was the YouTube home feed, the
 * same for everybody. This takes the songs with real play time from the last weeks, asks YouTube
 * for what sits next to them, and keeps only songs the listener has not already worn out. It is
 * one request per seed and nothing is cached, so it can be called from Home and from the Library.
 */
object HaloActivity {
    suspend fun recommendations(
        database: MusicDatabase,
        hideExplicit: Boolean,
        seedCount: Int = 2,
        limit: Int = 30,
    ): List<SongItem> = withContext(Dispatchers.IO) {
        val since = System.currentTimeMillis() - 86400000L * 7 * 8
        val history = database.mostPlayedSongs(since, limit = 12).first()
        if (history.isEmpty()) return@withContext emptyList()
        val seeds = history.shuffled().take(seedCount)
        val alreadyKnown = history.map { it.id }.toHashSet()

        val pool = ArrayList<SongItem>()
        for (seed in seeds) {
            val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id))
                .getOrNull()?.relatedEndpoint ?: continue
            val page = YouTube.related(endpoint).getOrNull() ?: continue
            pool += page.songs
                .filterExplicit(hideExplicit)
                .filter { !it.isVideoSong && it.id !in alreadyKnown }
        }
        if (pool.isEmpty()) return@withContext emptyList()

        diversify(pool.distinctBy { it.id }.shuffled(), limit)
    }

    /**
     * Spreads the result across artists, so a shelf seeded from three tracks does not turn into
     * six songs by one composer. Topped up afterwards if there was not enough variety.
     */
    fun diversify(songs: List<SongItem>, limit: Int): List<SongItem> {
        if (songs.size <= limit) return songs
        val picked = ArrayList<SongItem>(limit)
        val seenIds = HashSet<String>(limit * 2)
        val seenArtists = HashSet<String>(limit)
        for (song in songs) {
            val artist = song.artists.firstOrNull()?.name.orEmpty()
            if (artist.isNotEmpty() && !seenArtists.add(artist)) continue
            if (!seenIds.add(song.id)) continue
            picked += song
            if (picked.size == limit) return picked
        }
        for (song in songs) {
            if (picked.size == limit) break
            if (seenIds.add(song.id)) picked += song
        }
        return picked
    }

    /** A window of [pool] that moves by a few covers, so a rotation never looks like a reset. */
    fun window(pool: List<SongItem>, size: Int, offset: Int): List<SongItem> {
        if (pool.size <= size) return pool
        val start = ((offset % pool.size) + pool.size) % pool.size
        return List(size) { index -> pool[(start + index) % pool.size] }
    }

    fun nextOffset(current: Int, size: Int, step: Int): Int =
        if (size <= 0) 0 else (current + step) % size
}
