package com.maloy.muzza.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LocalSearchViewModel @Inject constructor(
    private val database: MusicDatabase,
) : ViewModel() {
    val query = MutableStateFlow("")
    val filter = MutableStateFlow(LocalFilter.ALL)

    /** The last searches, newest first, for the chips under an empty query. */
    val history = database.searchHistory()
        .map { rows -> rows.map { it.query }.filter { it.isNotBlank() }.distinct().take(HISTORY_SIZE) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val libraryTitles = database.librarySongTitles()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val result = combine(query, filter) { query, filter ->
        query to filter
    }.flatMapLatest { (query, filter) ->
        if (query.isBlank()) {
            flowOf(LocalSearchResult("", filter, emptyMap()))
        } else {
            exact(query, filter).flatMapLatest { exact ->
                if (exact.values.any { it.isNotEmpty() }) {
                    flowOf(LocalSearchResult(query, filter, exact))
                } else {
                    // Nothing matched word for word, so try a loose subsequence match before
                    // giving up, and offer the closest title we know as a correction.
                    fuzzy(query, filter).map { fuzzy ->
                        LocalSearchResult(
                            query = query,
                            filter = filter,
                            map = fuzzy,
                            didYouMean = suggest(query, libraryTitles.value),
                            isFuzzy = fuzzy.values.any { it.isNotEmpty() },
                        )
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, LocalSearchResult("", filter.value, emptyMap()))

    private fun exact(query: String, filter: LocalFilter): Flow<Map<LocalFilter, List<LocalItem>>> =
        when (filter) {
            LocalFilter.ALL -> combine(
                database.searchSongs(query, PREVIEW_SIZE),
                database.searchAlbums(query, PREVIEW_SIZE),
                database.searchArtists(query, PREVIEW_SIZE),
                database.searchPlaylists(query, PREVIEW_SIZE),
            ) { songs, albums, artists, playlists ->
                group(songs + albums + artists + playlists)
            }

            LocalFilter.SONG -> database.searchSongs(query).map(::group)
            LocalFilter.ALBUM -> database.searchAlbums(query).map(::group)
            LocalFilter.ARTIST -> database.searchArtists(query).map(::group)
            LocalFilter.PLAYLIST -> database.searchPlaylists(query).map(::group)
        }

    private fun fuzzy(query: String, filter: LocalFilter): Flow<Map<LocalFilter, List<LocalItem>>> {
        val pattern = fuzzyPattern(query) ?: return flowOf(emptyMap())
        return when (filter) {
            LocalFilter.ALL -> combine(
                database.fuzzySearchSongs(pattern, PREVIEW_SIZE),
                database.fuzzySearchAlbums(pattern, PREVIEW_SIZE),
                database.fuzzySearchArtists(pattern, PREVIEW_SIZE),
                database.fuzzySearchPlaylists(pattern, PREVIEW_SIZE),
            ) { songs, albums, artists, playlists ->
                group(songs + albums + artists + playlists)
            }

            LocalFilter.SONG -> database.fuzzySearchSongs(pattern).map(::group)
            LocalFilter.ALBUM -> database.fuzzySearchAlbums(pattern).map(::group)
            LocalFilter.ARTIST -> database.fuzzySearchArtists(pattern).map(::group)
            LocalFilter.PLAYLIST -> database.fuzzySearchPlaylists(pattern).map(::group)
        }
    }

    private fun group(items: List<LocalItem>): Map<LocalFilter, List<LocalItem>> =
        items.distinctBy { it.id }.groupBy {
            when (it) {
                is Song -> LocalFilter.SONG
                is Album -> LocalFilter.ALBUM
                is Artist -> LocalFilter.ARTIST
                is Playlist -> LocalFilter.PLAYLIST
            }
        }

    companion object {
        const val PREVIEW_SIZE = 3
        private const val HISTORY_SIZE = 8

        /** "%b%a%n%" for "ban": the letters in order, anywhere in the title. */
        fun fuzzyPattern(query: String): String? {
            val letters = query.filterNot { it.isWhitespace() || it == '%' || it == '\'' }
            if (letters.length < 2) return null
            return "%" + letters.toCharArray().joinToString("%") { it.toString() } + "%"
        }

        /**
         * Suggests a library title when the query looks like a near miss. Only titles whose words
         * are close in length are considered, so "adele" is not corrected to a 40-character title,
         * and a query that already appears in a title is left alone.
         */
        fun suggest(query: String, titles: List<String>): String? {
            val q = query.trim().lowercase()
            if (q.length < 3) return null
            var best: String? = null
            var bestDistance = Int.MAX_VALUE
            val limit = maxOf(1, q.length / 3)

            titles.forEach { title ->
                val lower = title.lowercase()
                // Skip this title, not the whole search: a single title that happens to contain
                // the query used to cancel the suggestion for every other title too.
                if (lower.contains(q)) return@forEach
                val words = lower.split(' ', '-', '(', ')', ',')
                words.forEach { word ->
                    if (word.isEmpty() || kotlin.math.abs(word.length - q.length) > limit) return@forEach
                    val distance = editDistance(q, word)
                    if (distance < bestDistance) {
                        bestDistance = distance
                        best = title
                    }
                }
            }
            return if (bestDistance <= limit) best else null
        }

        /** Plain Levenshtein distance; the strings here are one or two words. */
        private fun editDistance(a: String, b: String): Int {
            if (a == b) return 0
            var previous = IntArray(b.length + 1) { it }
            var current = IntArray(b.length + 1)
            for (i in 1..a.length) {
                current[0] = i
                for (j in 1..b.length) {
                    val substitution = previous[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
                    current[j] = minOf(previous[j] + 1, current[j - 1] + 1, substitution)
                }
                val swap = previous
                previous = current
                current = swap
            }
            return previous[b.length]
        }
    }
}

enum class LocalFilter {
    ALL, SONG, ALBUM, ARTIST, PLAYLIST
}

data class LocalSearchResult(
    val query: String,
    val filter: LocalFilter,
    val map: Map<LocalFilter, List<LocalItem>>,
    /** A close library title offered when nothing matched exactly. */
    val didYouMean: String? = null,
    /** True when the rows came from the loose subsequence match rather than the exact one. */
    val isFuzzy: Boolean = false,
)
