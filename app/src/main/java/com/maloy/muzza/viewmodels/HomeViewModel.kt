package com.maloy.muzza.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maloy.innertube.YouTube
import com.maloy.innertube.models.AlbumItem
import com.maloy.innertube.models.PlaylistItem
import com.maloy.innertube.models.SongItem
import com.maloy.innertube.models.WatchEndpoint
import com.maloy.innertube.models.YTItem
import com.maloy.innertube.models.filterExplicit
import com.maloy.innertube.pages.ExplorePage
import com.maloy.innertube.pages.HomePage
import com.maloy.muzza.constants.ContentLanguageKey
import com.maloy.muzza.constants.HideExplicitKey
import com.maloy.muzza.constants.LanguageCodeToName
import com.maloy.muzza.constants.MusicLanguages
import com.maloy.muzza.constants.MusicLanguagesKey
import com.maloy.muzza.constants.PlaylistSortType
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.Album
import com.maloy.muzza.db.entities.Artist
import com.maloy.muzza.db.entities.LocalItem
import com.maloy.muzza.db.entities.Playlist
import com.maloy.muzza.db.entities.Song
import com.maloy.muzza.models.SimilarRecommendation
import com.maloy.muzza.models.data.CommunityPlaylistItem
import com.maloy.muzza.models.data.DailyDiscoverItem
import com.maloy.muzza.utils.CacheUtils
import com.maloy.muzza.utils.HaloActivity
import com.maloy.muzza.utils.SyncUtils
import com.maloy.muzza.utils.dataStore
import com.maloy.muzza.utils.get
import com.maloy.muzza.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

@HiltViewModel
class HomeViewModel @Inject constructor(
    @ApplicationContext val context: Context,
    private val syncUtils: SyncUtils,
    private val cacheUtils: CacheUtils,
    val database: MusicDatabase,
) : ViewModel() {
    val isRefreshing = MutableStateFlow(false)
    val isLoading = MutableStateFlow(false)
    val isRandomizing = MutableStateFlow(false)

    val quickPicks = MutableStateFlow<List<Song>?>(null)
    val dailyDiscover = MutableStateFlow<List<DailyDiscoverItem>?>(null)
    val communityPlaylists = MutableStateFlow<List<CommunityPlaylistItem>?>(null)
    val forgottenFavorites = MutableStateFlow<List<Song>?>(null)
    val keepListening = MutableStateFlow<List<LocalItem>?>(null)
    val recommendedForYou = MutableStateFlow<List<YTItem>?>(null)

    /**
     * Kannada songs are their own shelf, independent of the feed's content language: a listener
     * who set the app to Hindi should still find Kannada music on Home without changing settings.
     */
    val kannadaSongs = MutableStateFlow<List<SongItem>?>(null)

    /**
     * Activity shelf: neighbours of the songs this listener actually plays, not the generic feed.
     * Null until there is enough listening history to seed it, so a new install never shows an
     * empty "because you've been listening" row.
     */
    val activitySongs = MutableStateFlow<List<SongItem>?>(null)

    /**
     * The second language shelf, the one the listener picks in Settings › Home shelves. It sits
     * next to the Kannada shelf and behaves the same way: its own query, its own pool, its own
     * slow rotation. Null until a language is chosen.
     */
    val languageShelfSongs = MutableStateFlow<List<SongItem>?>(null)
    val languageShelfTitle = MutableStateFlow("")
    val similarRecommendations = MutableStateFlow<List<SimilarRecommendation>?>(null)
    val homePage = MutableStateFlow<HomePage?>(null)
    val explorePage = MutableStateFlow<ExplorePage?>(null)
    val selectedChip = MutableStateFlow<HomePage.Chip?>(null)
    val playlists = database.playlists(
        PlaylistSortType.CREATE_DATE, descending = false
    ).stateIn(viewModelScope, SharingStarted.Lazily, null)
    val recentActivity = database.recentActivity()
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val speedDialItems: StateFlow<List<YTItem>> =
        combine(
            database.speedDialDao.getAll(),
            homePage,
            keepListening,
            quickPicks
        ) { pinned, home, keepListening, quick ->
            val pinnedItems = pinned.map { it.toYTItem() }
            val filled = pinnedItems.toMutableList()
            val targetSize = 27

            home?.sections?.flatMap { it.items }?.let { homeItems ->
                val needed = targetSize - filled.size
                if (needed > 0) {
                    val available = homeItems
                        .filter { item -> filled.none { p -> p.id == item.id } }
                    filled.addAll(available.take(needed))
                }
            }

            if (filled.size < targetSize) {
                keepListening?.let { k ->
                    val needed = targetSize - filled.size
                    val available = k.filter { item ->
                        if (item is Song && item.song.isLocal) return@filter false
                        filled.none { p -> p.id == item.id }
                    }.mapNotNull { item ->
                        when (item) {
                            is Song -> SongItem(
                                id = item.id,
                                title = item.title,
                                artists = item.artists.map { artist ->
                                    com.maloy.innertube.models.Artist(
                                        name = artist.name,
                                        id = artist.id
                                    )
                                },
                                album = item.album.let { album ->
                                    com.maloy.innertube.models.Album(
                                        name = album?.title ?: "",
                                        id = album?.id ?: ""
                                    )
                                },
                                thumbnail = item.thumbnailUrl ?: "",
                                explicit = item.song.explicit,
                                isVideoSongChange = item.song.isVideoSong
                            )
                            is Album -> AlbumItem(
                                browseId = item.id,
                                playlistId = item.album.playlistId ?: "",
                                title = item.title,
                                artists = item.artists.map { artist ->
                                    com.maloy.innertube.models.Artist(
                                        name = artist.name,
                                        id = artist.id
                                    )
                                },
                                year = item.album.year,
                                thumbnail = item.thumbnailUrl ?: "",
                                radioEndpoint = null
                            )
                            is Playlist -> PlaylistItem(
                                id = item.playlist.browseId!!,
                                title = item.playlist.name,
                                thumbnail = item.playlist.thumbnailUrl ?: "",
                                author = item.playlist.let {
                                    com.maloy.innertube.models.Artist(
                                        id = it.playlistAuthorsId,
                                        name = it.playlistAuthorName.orEmpty()
                                    )
                                },
                                authorAvatarUrl = null,
                                songCountText = null,
                                playEndpoint = null,
                                shuffleEndpoint = null,
                                radioEndpoint = null
                            )
                            else -> null
                        }
                    }
                    filled.addAll(available.take(needed))
                }
            }

            if (filled.size < targetSize) {
                quick?.let { q ->
                    val needed = targetSize - filled.size
                    val available = q.filter { song ->
                        if (song.song.isLocal) return@filter false
                        filled.none { p -> p.id == song.id }
                    }.map { song ->
                        SongItem(
                            id = song.id,
                            title = song.title,
                            artists = song.artists.map { artist ->
                                com.maloy.innertube.models.Artist(
                                    name = artist.name,
                                    id = artist.id
                                )
                            },
                            album = song.album.let { album ->
                                com.maloy.innertube.models.Album(
                                    name = album?.title ?: "",
                                    id = album?.id ?: ""
                                )
                            },
                            thumbnail = song.thumbnailUrl ?: "",
                            explicit = song.song.explicit,
                            isVideoSongChange = song.song.isVideoSong
                        )
                    }
                    filled.addAll(available.take(needed))
                }
            }

            filled.take(targetSize)
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val previousHomePage = MutableStateFlow<HomePage?>(null)

    private val allLocalItems = MutableStateFlow<List<LocalItem>>(emptyList())
    private val allYtItems = MutableStateFlow<List<YTItem>>(emptyList())

    /**
     * The shelves show a window of a wider pool. Keeping the pool in memory is what lets the row
     * change between visits without another network round trip: rotating is a slice of a list,
     * not a reload, so it costs nothing on the frame that draws it.
     */
    private var recommendationPool: List<SongItem> = emptyList()
    private var kannadaPool: List<SongItem> = emptyList()
    private var activityPool: List<SongItem> = emptyList()
    private var activityOffset = 0
    private var recommendationOffset = 0
    private var kannadaOffset = 0
    private var kannadaQueryIndex = 0
    private var languagePool: List<SongItem> = emptyList()
    private var languageOffset = 0
    private var languageQueryIndex = 0
    private var languageCode: String? = null
    private var lastRotationAt = 0L

    /** Which secondary shelf is due to turn next. */
    private var secondaryRotationSlot = 0

    /**
     * Moves the shelves on to the next window of their pools, on a slow clock.
     *
     * This used to turn every fifteen seconds and move every shelf at once, so Home read as a slot
     * machine: glance away, look back, and every cover was new. Three rules now keep it calm — a
     * shelf turns at most once every five minutes, it moves by a short step instead of half the
     * row, and only one of the secondary rows (Kannada, the extra language, activity) turns per
     * cycle, so most of what the listener was looking at is still there afterwards. Five minutes
     * sits between "changed while I was reading it" and "frozen for the whole session".
     *
     * Everything here is local and allocation-light: rotating is a slice of a list already in
     * memory, not another network round trip.
     */
    fun rotateRecommendations(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastRotationAt < MIN_ROTATION_INTERVAL_MS) return
        lastRotationAt = now

        if (recommendationPool.size > RECOMMENDATION_SHELF_SIZE) {
            recommendationOffset = nextOffset(recommendationOffset, recommendationPool.size)
            recommendedForYou.value = rotatingWindow(
                recommendationPool,
                RECOMMENDATION_SHELF_SIZE,
                recommendationOffset,
            )
        }

        rotateOneSecondaryShelf()
    }

    /**
     * Turns exactly one secondary shelf, round robin. Two rows changing on the same frame is what
     * made the page feel like it was shuffling itself; one row at a time reads as a refresh.
     */
    private fun rotateOneSecondaryShelf() {
        when (secondaryRotationSlot) {
            0 -> if (kannadaPool.size > KANNADA_SHELF_SIZE) {
                kannadaOffset = nextOffset(kannadaOffset, kannadaPool.size)
                kannadaSongs.value = rotatingWindow(kannadaPool, KANNADA_SHELF_SIZE, kannadaOffset)
            }

            1 -> if (languagePool.size > KANNADA_SHELF_SIZE) {
                languageOffset = nextOffset(languageOffset, languagePool.size)
                languageShelfSongs.value =
                    rotatingWindow(languagePool, KANNADA_SHELF_SIZE, languageOffset)
            }

            else -> if (activityPool.size > KANNADA_SHELF_SIZE) {
                activityOffset = nextOffset(activityOffset, activityPool.size)
                activitySongs.value =
                    rotatingWindow(activityPool, KANNADA_SHELF_SIZE, activityOffset)
            }
        }
        secondaryRotationSlot = (secondaryRotationSlot + 1) % 3
    }

    /**
     * Switches the extra language shelf. Called from Home with the stored preference, so the view
     * model never has to reach into DataStore itself.
     */
    fun setLanguageShelf(code: String?) {
        val next = code?.trim()?.takeIf { it.isNotEmpty() && it != "kn" }
        if (next == languageCode) return
        languageCode = next
        languagePool = emptyList()
        languageOffset = 0
        languageQueryIndex = 0
        if (next == null) {
            languageShelfSongs.value = null
            languageShelfTitle.value = ""
            return
        }
        languageShelfTitle.value = com.maloy.muzza.constants.HaloLanguageNames.of(next) + " songs"
        languageShelfSongs.value = null
        viewModelScope.launch(Dispatchers.IO) { loadLanguageSongs(hideExplicit = false) }
    }

    /**
     * Slides the window by a few covers instead of half the pool. Rotating by half replaced the
     * whole shelf at once, which read as a jump cut: every cover changed, every image had to be
     * decoded again and the row scrolled under the finger. A short step keeps most of the shelf
     * recognisable - the rota feels alive, not reset.
     */
    private fun nextOffset(current: Int, size: Int): Int =
        (current + ROTATION_STEP) % size

    private fun rotatingWindow(pool: List<SongItem>, size: Int, offset: Int): List<SongItem> {
        if (pool.size <= size) return pool
        val start = ((offset % pool.size) + pool.size) % pool.size
        return List(size) { index -> pool[(start + index) % pool.size] }
    }

    /**
     * Spreads the pool across artists first, then tops the shelf up if there was not enough
     * variety. A recommendation row that shows five songs by the same artist reads as a bug.
     */
    private fun diversifySongs(songs: List<SongItem>, limit: Int): List<SongItem> {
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

    private val _isLoadingMore = MutableStateFlow(false)
    fun loadMoreYouTubeItems(continuation: String?) {
        if (continuation == null || _isLoadingMore.value) return

        viewModelScope.launch(Dispatchers.IO) {
            _isLoadingMore.value = true
            val nextSections = YouTube.home(continuation).getOrNull() ?: run {
                _isLoadingMore.value = false
                return@launch
            }
            homePage.value = nextSections.copy(
                chips = homePage.value?.chips,
                sections = homePage.value?.sections.orEmpty() + nextSections.sections
            )
            _isLoadingMore.value = false
        }
    }

    suspend fun getRandomItem(): YTItem? {
        try {
            isRandomizing.value = true
            kotlinx.coroutines.delay(1000)

            val all = speedDialItems.value.distinctBy { it.id }
            if (all.isEmpty()) return null

            val userSongs = all.filterIsInstance<SongItem>().filter { !it.isVideoSongChange }
            val others = all.filter { it !is SongItem }

            val pickFromUser = userSongs.isNotEmpty() &&
                    (others.isEmpty() || Random.nextFloat() < 0.8f)

            return (if (pickFromUser) userSongs else others.ifEmpty { all })
                .shuffled()
                .firstOrNull()
        } finally {
            isRandomizing.value = false
        }
    }

    private suspend fun getDailyDiscover() {
        val likedSongs = database.likedSongsByCreateDateAsc().first()
        if (likedSongs.isEmpty()) return

        val seeds = likedSongs.shuffled().distinctBy { it.id }.take(5)

        val items = java.util.Collections.synchronizedList(mutableListOf<DailyDiscoverItem>())

        coroutineScope {
            seeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            val recommendations = page.songs
                                .filter { item ->
                                    if (item.isVideoSong) return@filter false
                                    if (item.explicit) return@filter false
                                    true
                                }
                                .shuffled()

                            val recommendation = recommendations.firstOrNull { rec ->
                                rec.id != seed.id
                            }

                            if (recommendation != null) {
                                items.add(
                                    DailyDiscoverItem(
                                        seed = seed,
                                        recommendation = recommendation,
                                        relatedEndpoint = endpoint
                                    )
                                )
                            }
                        }
                    }
                }
            }.joinAll()
        }
        dailyDiscover.value = items.toList().distinctBy { it.recommendation.id }.shuffled()
    }

    private suspend fun loadLocalData() {
        quickPicks.value = database.quickPicks()
            .first().shuffled().take(20)

        forgottenFavorites.value = database.forgottenFavorites()
            .first().shuffled().take(20)

        val fromTimeStamp = System.currentTimeMillis() - 86400000 * 7 * 2
        val keepListeningSongs = database.mostPlayedSongs(fromTimeStamp, limit = 15, offset = 5)
            .first().shuffled().take(10)
        val keepListeningAlbums = database.mostPlayedAlbums(fromTimeStamp, limit = 8, offset = 2)
            .first().filter { it.album.thumbnailUrl != null }.shuffled().take(5)
        val keepListeningPlaylists = database.mostPlayedPlaylists(fromTimeStamp, limit = 8, offset = 2)
            .first().filter { it.playlist.thumbnailUrl != null }.shuffled().take(5)
        val keepListeningArtists = database.mostPlayedArtists(fromTimeStamp)
            .first().filter { it.artist.isYouTubeArtist && it.artist.thumbnailUrl != null }.shuffled().take(5)
        keepListening.value = (keepListeningSongs + keepListeningAlbums + keepListeningPlaylists + keepListeningArtists).shuffled()

        allLocalItems.value = (quickPicks.value.orEmpty() + forgottenFavorites.value.orEmpty() + keepListening.value.orEmpty())
            .filter { it is Song || it is Album }
    }

    suspend fun load() {
        isLoading.value = true
        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
        // The listener can follow more than one music language. The first one is the primary and
        // drives the feed; the rest are fetched separately and folded into the recommended shelf,
        // so picking Hindi and Tamil does not mean one of them is silently ignored.
        val musicLanguages = MusicLanguages.selected(
            raw = context.dataStore[MusicLanguagesKey],
            legacy = context.dataStore[ContentLanguageKey],
        )
        loadLocalData()

        // The feed goes first. It used to wait behind three artist radios and two song radios,
        // fetched one after another, before the screen could draw anything — a queue in the lobby
        // rather than a slow network. Now the shelf-bearing request is the only thing the first
        // paint waits for; everything that decorates it loads behind a screen that already works.
        YouTube.home(language = musicLanguages.firstOrNull()).onSuccess { page ->
            homePage.value = page.filterExplicit(hideExplicit)
        }.onFailure {
            reportException(it)
        }
        isLoading.value = false

        loadPersonalization(hideExplicit, musicLanguages)
    }

    /**
     * Everything Home decorates itself with once the feed is on screen: radios, the extra
     * languages, Explore, the compact shelves and the community rows. Independent requests run
     * together instead of in a chain.
     */
    private suspend fun loadPersonalization(
        hideExplicit: Boolean,
        musicLanguages: List<String>,
    ) {
        val fromTimeStamp = System.currentTimeMillis() - 86400000 * 7 * 2

        val (artistRecommendations, songRecommendations) = coroutineScope {
            val artistSeeds = database.mostPlayedArtists(fromTimeStamp, limit = 10).first()
                .filter { it.artist.isYouTubeArtist }
                .shuffled().take(3)
            val songSeeds = database.mostPlayedSongs(fromTimeStamp, limit = 10).first()
                .filter { it.album != null }
                .shuffled().take(2)

            // Five independent radios, fetched together instead of one after the other.
            val artistJobs = artistSeeds.map { artist ->
                async<SimilarRecommendation?>(Dispatchers.IO) {
                    val items = mutableListOf<YTItem>()
                    YouTube.artist(artist.id).onSuccess { page ->
                        items += page.sections.getOrNull(page.sections.size - 2)?.items.orEmpty()
                        items += page.sections.lastOrNull()?.items.orEmpty()
                    }
                    val filtered = items.filterExplicit(hideExplicit).shuffled()
                    if (filtered.isEmpty()) null
                    else SimilarRecommendation(title = artist, items = filtered)
                }
            }
            val songJobs = songSeeds.map { song ->
                async<SimilarRecommendation?>(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()
                        ?.relatedEndpoint ?: return@async null
                    val page = YouTube.related(endpoint).getOrNull() ?: return@async null
                    val items = (page.songs.shuffled().take(8) +
                            page.albums.shuffled().take(4) +
                            page.artists.shuffled().take(4) +
                            page.playlists.shuffled().take(4))
                        .filterExplicit(hideExplicit)
                        .shuffled()
                    if (items.isEmpty()) null
                    else SimilarRecommendation(title = song, items = items)
                }
            }
            artistJobs.awaitAll().filterNotNull() to songJobs.awaitAll().filterNotNull()
        }
        similarRecommendations.value = (artistRecommendations + songRecommendations).shuffled()

        // One extra request per additional language, capped by MusicLanguages.MAX_LANGUAGES.
        // A failure here only costs the extra languages: the primary feed is already in place.
        val extraLanguagePages = if (musicLanguages.size > 1) {
            coroutineScope {
                musicLanguages.drop(1).map { language ->
                    async(Dispatchers.IO) { YouTube.home(language = language).getOrNull() }
                }.mapNotNull { it.await() }
            }
        } else {
            emptyList()
        }

        YouTube.explore().onSuccess { page ->
            val artists: Set<String>
            val favouriteArtists: Set<String>
            database.artistsByCreateDateAsc().first().let { list ->
                artists = list.map(Artist::id).toHashSet()
                favouriteArtists = list
                    .filter { it.artist.bookmarkedAt != null }
                    .map { it.id }
                    .toHashSet()
            }
            explorePage.value = page.copy(
                newReleaseAlbums = page.newReleaseAlbums
                    .sortedBy { album ->
                        if (album.artists.orEmpty().any { it.id in favouriteArtists }) 0
                        else if (album.artists.orEmpty().any { it.id in artists }) 1
                        else 2
                    }
                    .filterExplicit(hideExplicit)
            )
        }.onFailure {
            reportException(it)
        }

        syncUtils.syncRecentActivity()

        allYtItems.value = similarRecommendations.value?.flatMap { it.items }.orEmpty() +
                homePage.value?.sections?.flatMap { it.items }.orEmpty() +
                explorePage.value?.newReleaseAlbums.orEmpty()

        // A single compact shelf for the home screen. Songs only: the row is tiny and a cover
        // there should start playing, not open another page. Languages are interleaved so a
        // listener who picked two catalogue languages sees both instead of a shelf that is
        // entirely the primary one.
        val songsByLanguage = (listOfNotNull(homePage.value) + extraLanguagePages).map { page ->
            page.sections.flatMap { it.items }
                .filterExplicit(hideExplicit)
                .filterIsInstance<SongItem>()
                .filter { !it.isVideoSong }
                .distinctBy { it.id }
        }
        val interleaved = buildList {
            val cursors = songsByLanguage.map { it.iterator() }.toMutableList()
            while (size < 24 && cursors.any { it.hasNext() }) {
                cursors.forEach { cursor ->
                    if (cursor.hasNext() && size < 24) add(cursor.next())
                }
            }
        }
        val candidates = (
                interleaved +
                        similarRecommendations.value.orEmpty().flatMap { it.items }
                )
            .filterExplicit(hideExplicit)
            .filterIsInstance<SongItem>()
            .filter { !it.isVideoSong }
            .distinctBy { it.id }

        // A wider pool than the shelf shows, diversified by artist, so the row has somewhere to
        // rotate to and never reads as the same five songs in a row.
        recommendationPool = diversifySongs(candidates, RECOMMENDATION_POOL_SIZE)
        recommendationOffset = Random.nextInt(recommendationPool.size.coerceAtLeast(1))
        recommendedForYou.value = rotatingWindow(
            recommendationPool,
            RECOMMENDATION_SHELF_SIZE,
            recommendationOffset,
        )
        lastRotationAt = System.currentTimeMillis()

        loadKannadaSongs(hideExplicit)
        if (languageCode != null) loadLanguageSongs(hideExplicit)
        // Activity first, then the language shelf: the personal row is the one that must be right
        // when the screen opens, the language rows can settle a moment later.
        loadActivitySongs(hideExplicit)

        viewModelScope.launch(Dispatchers.IO) { getCommunityPlaylists() }
        viewModelScope.launch(Dispatchers.IO) { getDailyDiscover() }
    }

    /**
     * One search, cached in the view model. Failure only costs the shelf: the rest of Home is
     * already loaded, and a stale list from a previous refresh stays on screen.
     *
     * The query rotates as well as the results: "Kannada hit songs" every single time is what
     * made the shelf feel frozen. The new results are merged into the existing pool, so later
     * visits can rotate through everything already fetched without another request.
     */
    private suspend fun loadKannadaSongs(hideExplicit: Boolean) {
        val query = KANNADA_QUERIES[kannadaQueryIndex % KANNADA_QUERIES.size]
        kannadaQueryIndex++
        YouTube.search(
            query = query,
            filter = YouTube.SearchFilter.FILTER_SONG,
        ).onSuccess { result ->
            val songs = result.items
                .filterExplicit(hideExplicit)
                .filterIsInstance<SongItem>()
                .filter { !it.isVideoSong }
                .distinctBy { it.id }
            if (songs.isNotEmpty()) {
                val merged = (songs + kannadaPool)
                    .distinctBy { it.id }
                    .take(KANNADA_POOL_SIZE)
                kannadaPool = merged
                kannadaOffset = Random.nextInt(merged.size.coerceAtLeast(1))
                kannadaSongs.value = rotatingWindow(merged, KANNADA_SHELF_SIZE, kannadaOffset)
            }
        }.onFailure {
            reportException(it)
        }
    }

    /**
     * The activity shelf. Seeds come from real play time in the database, expansion comes from
     * YouTube's related endpoint, so the row reflects this listener's taste rather than the
     * generic home feed. The pool grows on each refresh and rotates between visits.
     */
    private suspend fun loadActivitySongs(hideExplicit: Boolean) {
        val songs = runCatching {
            HaloActivity.recommendations(
                database = database,
                hideExplicit = hideExplicit,
                seedCount = 2,
                limit = KANNADA_POOL_SIZE,
            )
        }.getOrElse {
            reportException(it)
            emptyList()
        }
        if (songs.isEmpty()) return
        activityPool = (songs + activityPool).distinctBy { it.id }.take(KANNADA_POOL_SIZE)
        activityOffset = Random.nextInt(activityPool.size.coerceAtLeast(1))
        activitySongs.value = rotatingWindow(activityPool, KANNADA_SHELF_SIZE, activityOffset)
    }

    /**
     * The extra language shelf. Same shape as the Kannada loader: the query rotates between a few
     * phrasings, results accumulate in a pool, and the shelf shows a window of it.
     */
    private suspend fun loadLanguageSongs(hideExplicit: Boolean) {
        val code = languageCode ?: return
        val name = com.maloy.muzza.constants.HaloLanguageNames.of(code)
        // Plain-language phrasings first. "<language> songs" and "top <language> songs" return a
        // much more representative set than a stack of superlatives, which used to fill the shelf
        // with the same few film tracks and short clips.
        val queries = listOf(
            "$name songs",
            "top $name songs",
            "best $name songs",
            "$name hit songs",
            "$name melody songs",
            "$name new songs 2026",
        )
        val query = queries[languageQueryIndex % queries.size]
        languageQueryIndex++
        YouTube.search(
            query = query,
            filter = YouTube.SearchFilter.FILTER_SONG,
        ).onSuccess { result ->
            val songs = result.items
                .filterExplicit(hideExplicit)
                .filterIsInstance<SongItem>()
                .filter { !it.isVideoSong }
                // Short clips are not songs; they used to slip into the shelf and make it look
                // random. Keep anything with no duration reported, drop clips under a minute.
                .filter { (it.duration ?: 60) >= 60 }
                .distinctBy { it.id }
            if (songs.isNotEmpty()) {
                // Spread the pool across artists so every window of the shelf has range, not six
                // tracks from one composer.
                val merged = diversifySongs(
                    (songs + languagePool).distinctBy { it.id },
                    KANNADA_POOL_SIZE,
                )
                languagePool = merged
                languageOffset = Random.nextInt(merged.size.coerceAtLeast(1))
                languageShelfSongs.value =
                    rotatingWindow(merged, KANNADA_SHELF_SIZE, languageOffset)
            }
        }.onFailure {
            reportException(it)
        }
    }

    private suspend fun getCommunityPlaylists() {
        val fromTimeStamp = System.currentTimeMillis() - 86400000L * 7 * 4
        val artistSeeds = database.mostPlayedArtists(fromTimeStamp, limit = 10).first()
            .filter { it.artist.isYouTubeArtist }
            .shuffled().take(3)
        val songSeeds = database.mostPlayedSongs(fromTimeStamp, limit = 5).first()
            .shuffled().take(2)

        val candidatePlaylists = java.util.Collections.synchronizedList(mutableListOf<PlaylistItem>())

        coroutineScope {
            artistSeeds.forEach { seed ->
                launch(Dispatchers.IO) {
                    YouTube.artist(seed.id).onSuccess { page ->
                        page.sections.forEach { section ->
                            section.items.filterIsInstance<PlaylistItem>().forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" &&
                                    playlist.author?.name != "YouTube" &&
                                    playlist.author?.name != "Playlist" &&
                                    playlist.author?.name != seed.artist.name &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }

            songSeeds.map { seed ->
                launch(Dispatchers.IO) {
                    val endpoint = YouTube.next(WatchEndpoint(videoId = seed.id)).getOrNull()?.relatedEndpoint
                    if (endpoint != null) {
                        YouTube.related(endpoint).onSuccess { page ->
                            page.playlists.forEach { playlist ->
                                if (playlist.author?.name != "YouTube Music" &&
                                    playlist.author?.name != "YouTube" &&
                                    playlist.author?.name != "Playlist" &&
                                    !playlist.id.startsWith("RD") &&
                                    !playlist.id.startsWith("OLAK")
                                ) {
                                    candidatePlaylists.add(playlist)
                                }
                            }
                        }
                    }
                }
            }
        }

        val uniqueCandidates = candidatePlaylists.distinctBy { it.id }.shuffled().take(5)
        val playlists = java.util.Collections.synchronizedList(mutableListOf<CommunityPlaylistItem>())
        coroutineScope {
            uniqueCandidates.map { playlist ->
                launch(Dispatchers.IO) {
                    YouTube.playlist(playlist.id).onSuccess { page ->
                        val songs = page.songs.take(10)
                        if (songs.isNotEmpty()) {
                            val songCountText = page.playlist.songCountText ?: playlist.songCountText
                            val updatedPlaylist = playlist.copy(songCountText = songCountText)
                            playlists.add(CommunityPlaylistItem(updatedPlaylist, songs))
                        }
                    }
                }
            }.joinAll()
        }

        communityPlaylists.value = playlists.shuffled()
    }

    fun refresh() {
        if (isRefreshing.value) return
        viewModelScope.launch(Dispatchers.IO) {
            isRefreshing.value = true
            load()
            isRefreshing.value = false
        }
    }

    fun toggleChip(chip: HomePage.Chip?) {
        if (chip == null || chip == selectedChip.value && previousHomePage.value != null) {
            homePage.value = previousHomePage.value
            previousHomePage.value = null
            selectedChip.value = null
            viewModelScope.launch(Dispatchers.IO) {
                loadLocalData()
            }
            return
        }
        if (selectedChip.value == null) {
            previousHomePage.value = homePage.value
        }
        viewModelScope.launch(Dispatchers.IO) {
            loadLocalData()

            val nextSections = YouTube.home(params = chip.endpoint?.params).getOrNull() ?: return@launch
            homePage.value = nextSections.copy(
                chips = homePage.value?.chips,
                sections = nextSections.sections
            )
            selectedChip.value = chip

            allYtItems.value = similarRecommendations.value?.flatMap { it.items }.orEmpty() +
                    homePage.value?.sections?.flatMap { it.items }.orEmpty() +
                    explorePage.value?.newReleaseAlbums.orEmpty()
        }
    }

    private companion object {
        /** How many songs are shown in one recommendation shelf. */
        const val RECOMMENDATION_SHELF_SIZE = 24
        const val KANNADA_SHELF_SIZE = 20

        /** How many songs are kept in memory to rotate through. */
        const val RECOMMENDATION_POOL_SIZE = 60
        const val KANNADA_POOL_SIZE = 40

        /**
         * How long a shelf stays put. Under a minute and the row changes while the listener is
         * still reading it; over ten and a Home left open looks frozen. Five minutes is where a
         * shelf has actually been looked at before it turns.
         */
        const val MIN_ROTATION_INTERVAL_MS = 5 * 60 * 1000L

        /** Covers that move on each rotation: enough to notice, few enough to not read as a reset. */
        const val ROTATION_STEP = 4

        /**
         * Rotating searches for the Kannada shelf. Each refresh asks for the next one, so the
         * shelf reflects what is out there instead of one frozen query.
         */
        val KANNADA_QUERIES = listOf(
            "Kannada hit songs",
            "Kannada new songs",
            "Kannada melody songs",
            "Kannada romantic songs",
            "Kannada superhit songs",
            "Kannada songs 2026",
        )
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            load()
        }
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedSongs() }
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncSavedPlaylists() }
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncLikedAlbums() }
        viewModelScope.launch(Dispatchers.IO) { syncUtils.syncArtistsSubscriptions() }
        viewModelScope.launch(Dispatchers.IO) { cacheUtils.syncCachedSongs() }
    }
}
