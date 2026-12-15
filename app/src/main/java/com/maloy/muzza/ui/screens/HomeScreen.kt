package com.maloy.muzza.ui.screens

import android.annotation.SuppressLint
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.maloy.innertube.models.AlbumItem
import com.maloy.innertube.models.ArtistItem
import com.maloy.innertube.models.PlaylistItem
import com.maloy.innertube.models.SongItem
import com.maloy.innertube.models.WatchEndpoint
import com.maloy.innertube.models.YTItem
import com.maloy.innertube.pages.HomePage
import com.maloy.innertube.utils.parseCookieString
import com.maloy.muzza.LocalDatabase
import com.maloy.muzza.LocalListenTogetherManager
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.constants.AccountNameKey
import com.maloy.muzza.constants.ContentLanguageKey
import com.maloy.muzza.constants.MusicLanguages
import com.maloy.muzza.constants.MusicLanguagesKey
import com.maloy.muzza.constants.HaloBackdropPresetKey
import com.maloy.muzza.constants.HaloGlassCardBorderKey
import com.maloy.muzza.constants.HaloGlassCardCornerKey
import com.maloy.muzza.constants.HaloGlassCardFillKey
import com.maloy.muzza.constants.HaloGlassCardsKey
import com.maloy.muzza.constants.HaloPremiumCardTintKey
import com.maloy.muzza.constants.HaloPremiumCardsKey
import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.constants.HaloPresetKey
import com.maloy.muzza.constants.HaloLookPickedKey
import com.maloy.muzza.ui.halo.HaloFirstLookDialog
import com.maloy.muzza.constants.HeroImageAnchorKey
import com.maloy.muzza.constants.HeroImageAnchorXKey
import com.maloy.muzza.constants.HeroImageBlurKey
import com.maloy.muzza.constants.HeroImageBrightnessKey
import com.maloy.muzza.constants.HeroImageFullBleedKey
import com.maloy.muzza.constants.HeroImageScrollBlurKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.HeroImageZoomKey
import com.maloy.muzza.constants.GridThumbnailHeight
import com.maloy.muzza.constants.LanguageCodeToName
import com.maloy.muzza.constants.InnerTubeCookieKey
import com.maloy.muzza.constants.ListItemHeight
import com.maloy.muzza.constants.ListThumbnailSize
import com.maloy.muzza.constants.SYSTEM_DEFAULT
import com.maloy.muzza.constants.ShowContentFilterKey
import com.maloy.muzza.constants.ShowRecentActivityKey
import com.maloy.muzza.constants.ThumbnailCornerRadius
import com.maloy.muzza.db.entities.Album
import com.maloy.muzza.db.entities.Artist
import com.maloy.muzza.db.entities.LocalItem
import com.maloy.muzza.db.entities.Playlist
import com.maloy.muzza.db.entities.RecentActivityType.ALBUM
import com.maloy.muzza.db.entities.RecentActivityType.ARTIST
import com.maloy.muzza.db.entities.RecentActivityType.PLAYLIST
import com.maloy.muzza.db.entities.Song
import com.maloy.muzza.extensions.toMediaItem
import com.maloy.muzza.extensions.togglePlayPause
import com.maloy.muzza.listentogether.RoomRole
import com.maloy.muzza.models.toMediaMetadata
import com.maloy.muzza.playback.queues.ListQueue
import com.maloy.muzza.playback.queues.YouTubeAlbumRadio
import com.maloy.muzza.playback.queues.YouTubeQueue
import com.maloy.muzza.ui.component.AlbumGridItem
import com.maloy.muzza.ui.component.ArtistGridItem
import com.maloy.muzza.ui.component.ChipsRow
import com.maloy.muzza.ui.component.CommunityPlaylistCard
import com.maloy.muzza.ui.component.DailyDiscoverCard
import com.maloy.muzza.ui.component.LocalMenuState
import com.maloy.muzza.ui.component.NavigationTitle
import com.maloy.muzza.ui.component.NoInternetBottomSheet
import com.maloy.muzza.ui.component.PlaylistGridItem
import com.maloy.muzza.ui.component.SongGridItem
import com.maloy.muzza.ui.component.SongListItem
import com.maloy.muzza.ui.component.SpeedDialGridItem
import com.maloy.muzza.ui.component.YouTubeCardItem
import com.maloy.muzza.ui.component.YouTubeGridItem
import com.maloy.muzza.ui.component.shimmer.GridItemPlaceHolder
import com.maloy.muzza.ui.component.shimmer.ShimmerHost
import com.maloy.muzza.ui.component.shimmer.TextPlaceholder
import com.maloy.muzza.ui.halo.HaloCardStyle
import com.maloy.muzza.ui.halo.HaloGlassSpec
import com.maloy.muzza.ui.halo.HaloGlassTray
import com.maloy.muzza.ui.halo.HaloHomeHeader
import com.maloy.muzza.ui.halo.HaloBackdropPreset
import com.maloy.muzza.ui.halo.HaloFeedWallpaper
import com.maloy.muzza.ui.halo.HaloPresetBackdrop
import com.maloy.muzza.ui.halo.LocalHaloStyle
import com.maloy.muzza.ui.halo.maniacCoverflow
import com.maloy.muzza.ui.halo.maniacReveal
import com.maloy.muzza.ui.halo.haloCard
import com.maloy.muzza.ui.halo.haloShelfSurface
import com.maloy.muzza.ui.menu.AlbumMenu
import com.maloy.muzza.ui.menu.ArtistMenu
import com.maloy.muzza.ui.menu.PlaylistMenu
import com.maloy.muzza.ui.menu.SongMenu
import com.maloy.muzza.ui.menu.YouTubeAlbumMenu
import com.maloy.muzza.ui.menu.YouTubeArtistMenu
import com.maloy.muzza.ui.menu.YouTubePlaylistMenu
import com.maloy.muzza.ui.menu.YouTubeSongMenu
import com.maloy.muzza.ui.utils.SnapLayoutInfoProvider
import com.maloy.muzza.utils.isInternetAvailable
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.ui.halo.HomeShelves
import com.maloy.muzza.utils.rememberPreference
import com.maloy.muzza.viewmodels.HomeViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.min

/** How often an untouched Home screen moves both recommendation shelves on by themselves. */
/**
 * How often Home asks whether a shelf is due to turn. The view model owns the real rule (one turn
 * every five minutes, one secondary shelf at a time); this is only the clock that asks.
 */
private const val SHELF_ROTATION_TICK_MS = 60 * 1000L

@SuppressLint("SuspiciousIndentation")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val haptic = LocalHapticFeedback.current

    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState =
        listenTogetherManager?.role?.collectAsState(initial = RoomRole.GUEST)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val quickPicks by viewModel.quickPicks.collectAsState()
    val speedDialItems by viewModel.speedDialItems.collectAsState()
    val dailyDiscover by viewModel.dailyDiscover.collectAsState()
    val communityPlaylists by viewModel.communityPlaylists.collectAsState()
    val forgottenFavorites by viewModel.forgottenFavorites.collectAsState()
    val keepListening by viewModel.keepListening.collectAsState()
    val recommendedForYou by viewModel.recommendedForYou.collectAsState()
    val activitySongs by viewModel.activitySongs.collectAsState()
    val kannadaSongs by viewModel.kannadaSongs.collectAsState()
    val languageShelfSongs by viewModel.languageShelfSongs.collectAsState()
    val languageShelfTitle by viewModel.languageShelfTitle.collectAsState()

    // The listener's own playlists, read straight from the database: the Home shelf is the quick
    // way in, so it must show a playlist the moment it is created, not after a feed refresh.
    // A playlist made on this device is stored with bookmarkedAt = null, so the "saved" query
    // leaves it out; merging the local list too is what keeps the shelf from being empty for
    // anyone who never signed in to YouTube.
    val savedHomePlaylists by remember { database.playlistsByNameAsc() }
        .collectAsState(initial = emptyList())
    val localHomePlaylists by remember { database.localPlaylistsByNameAsc() }
        .collectAsState(initial = emptyList())
    val homePlaylists = remember(savedHomePlaylists, localHomePlaylists) {
        (savedHomePlaylists + localHomePlaylists)
            .distinctBy { it.playlist.id }
            .sortedBy { it.playlist.name.lowercase() }
    }

    // Which shelves Home draws, in which order, and whether the second language shelf is on.
    val (homeShelvesOrder) = rememberPreference(
        HaloExtra.HomeShelvesOrderKey,
        HomeShelves.encodeOrder(HomeShelves.all),
    )
    val (homeShelvesHidden) = rememberPreference(HaloExtra.HomeShelvesHiddenKey, "")
    val (homeLanguageEnabled) = rememberPreference(HaloExtra.HomeLanguageEnabledKey, false)
    val (homeLanguage) = rememberPreference(HaloExtra.HomeLanguageKey, "hi")

    LaunchedEffect(homeLanguageEnabled, homeLanguage) {
        viewModel.setLanguageShelf(if (homeLanguageEnabled) homeLanguage else null)
    }
    val similarRecommendations by viewModel.similarRecommendations.collectAsState()
    val homePage by viewModel.homePage.collectAsState()
    val explorePage by viewModel.explorePage.collectAsState()
    val recentActivity by viewModel.recentActivity.collectAsState()

    // Built once per data change instead of once per recomposition. The list is only used for the
    // "nothing to show yet" check, but the old expression allocated a fresh list every time any
    // collected state changed, including every play/pause.
    val allHomeItems = remember(
        quickPicks, speedDialItems, dailyDiscover, communityPlaylists,
        forgottenFavorites, keepListening, similarRecommendations, recentActivity,
    ) {
        quickPicks?.let {
            it + speedDialItems + dailyDiscover + communityPlaylists + forgottenFavorites +
                    keepListening + similarRecommendations + recentActivity
        }
    }

    val (showRecentActivity) = rememberPreference(ShowRecentActivityKey, defaultValue = true)
    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) {
        "SAPISID" in parseCookieString(innerTubeCookie)
    }

    val isLoading by viewModel.isLoading.collectAsState()
    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val selectedChip by viewModel.selectedChip.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()
    val coroutineScope = rememberCoroutineScope()

    val quickPicksLazyGridState = rememberLazyGridState()
    val forgottenFavoritesLazyGridState = rememberLazyGridState()

    val scope = rememberCoroutineScope()
    val lazylistState = rememberLazyListState()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val scrollToTop =
        backStackEntry?.savedStateHandle?.getStateFlow("scrollToTop", false)?.collectAsState()
    val context = LocalContext.current

    var showNoInternetDialog by remember { mutableStateOf(false) }

    if (isInternetAvailable(context) && (allHomeItems.isNullOrEmpty())) {
        LaunchedEffect(Unit) {
            viewModel.load()
        }
    }

    LaunchedEffect(scrollToTop?.value) {
        if (scrollToTop?.value == true) {
            lazylistState.animateScrollToItem(0)
            backStackEntry?.savedStateHandle?.set("scrollToTop", false)
        }
    }

    // The shelves move on to the next window of their pool when Home comes back to the
    // foreground and on a minute tick while it stays open, so a shelf left on screen does not
    // freeze on the same songs all session. Most of those calls are no-ops: the view model only
    // lets a shelf turn once every five minutes, and only one at a time, so glancing back at Home
    // shows the same covers rather than a new page. A tick never fires while a finger is scrolling:
    // a rotation between scrolls is invisible, one mid-scroll is a jerk.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.rotateRecommendations()
            while (true) {
                delay(SHELF_ROTATION_TICK_MS)
                if (!lazylistState.isScrollInProgress) {
                    viewModel.rotateRecommendations()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        snapshotFlow { lazylistState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
            .collect { lastVisibleIndex ->
                val len = lazylistState.layoutInfo.totalItemsCount
                if (lastVisibleIndex != null && lastVisibleIndex >= len - 3) {
                    viewModel.loadMoreYouTubeItems(homePage?.continuation)
                }
            }
    }

    if (!isInternetAvailable(context)) {
        LaunchedEffect(Unit) {
            showNoInternetDialog = true
        }
    }

    if (selectedChip != null) {
        BackHandler {
            viewModel.toggleChip(selectedChip)
        }
    }

    val localGridItem: @Composable (LocalItem, (() -> Unit)?) -> Unit = { it, playOverride ->
        when (it) {
            is Song -> SongGridItem(
                song = it,
                videoThumbnailRatio = false,
                onPlayClick = playOverride,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            it.song.albumId.let { albumId ->
                                if (albumId?.isNotEmpty() == true && !it.song.isVideoSong) {
                                    navController.navigate("album/${albumId}")
                                } else if (mediaMetadata?.id == it.id) {
                                    playerConnection.togglePlayPause()
                                }
                            }
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(
                                HapticFeedbackType.LongPress,
                            )
                            menuState.show {
                                SongMenu(
                                    originalSong = it,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ),
                isActive = it.id == mediaMetadata?.id,
                isPlaying = isPlaying,
                navController = navController
            )

            is Album -> AlbumGridItem(
                album = it,
                isActive = it.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = scope,
                navController = navController,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(onClick = {
                        navController.navigate("album/${it.id}")
                    }, onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            AlbumMenu(
                                originalAlbum = it,
                                navController = navController,
                                onDismiss = menuState::dismiss
                            )
                        }
                    })
            )

            is Artist -> ArtistGridItem(
                artist = it,
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            navController.navigate("artist/${it.id}")
                        },
                        onLongClick = {
                            haptic.performHapticFeedback(
                                HapticFeedbackType.LongPress,
                            )
                            menuState.show {
                                ArtistMenu(
                                    originalArtist = it,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ),
            )

            is Playlist -> {
                PlaylistGridItem(
                    playlist = it,
                    thumbnail = Icons.AutoMirrored.Rounded.QueueMusic,
                    isActive = it.id == mediaMetadata?.playlist?.id,
                    isPlaying = isPlaying,
                    coroutineScope = coroutineScope,
                    navController = navController,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                navController.navigate("local_playlist/${it.id}")
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(
                                    HapticFeedbackType.LongPress,
                                )
                                menuState.show {
                                    PlaylistMenu(
                                        playlist = it,
                                        navController = navController,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss
                                    )
                                }
                            }
                        )
                )
            }
        }
    }

    val ytGridItem: @Composable (YTItem) -> Unit = { item ->
        YouTubeGridItem(
            item = item,
            videoThumbnailSize = when (item) {
                is SongItem -> item.isVideoSong
                else -> true
            },
            isActive = item.id in listOf(
                mediaMetadata?.album?.id,
                mediaMetadata?.id,
                mediaMetadata?.playlist?.id
            ),
            isPlaying = isPlaying,
            navController = navController,
            modifier = Modifier
                .combinedClickable(
                    onClick = {
                        when (item) {
                            is SongItem -> {
                                if (!item.isVideoSong) {
                                    navController.navigate("album/${item.album?.id}")
                                } else {
                                    if (mediaMetadata?.id == item.id) {
                                        playerConnection.togglePlayPause()
                                    }
                                }
                            }

                            is AlbumItem -> navController.navigate("album/${item.id}")
                            is ArtistItem -> navController.navigate("artist/${item.id}")
                            is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            when (item) {
                                is SongItem -> YouTubeSongMenu(
                                    song = item,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )

                                is AlbumItem -> YouTubeAlbumMenu(
                                    albumItem = item,
                                    navController = navController,
                                    onDismiss = menuState::dismiss
                                )

                                is ArtistItem -> YouTubeArtistMenu(
                                    artist = item,
                                    onDismiss = menuState::dismiss
                                )

                                is PlaylistItem -> YouTubePlaylistMenu(
                                    navController = navController,
                                    playlist = item,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss
                                )
                            }
                        }
                    }
                )
        )
    }

    LaunchedEffect(quickPicks) {
        quickPicksLazyGridState.scrollToItem(0)
    }

    LaunchedEffect(forgottenFavorites) {
        forgottenFavoritesLazyGridState.scrollToItem(0)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pullToRefresh(
                state = pullRefreshState,
                isRefreshing = isRefreshing,
                onRefresh = viewModel::refresh
            ),
        contentAlignment = Alignment.TopStart
    ) {
        val horizontalLazyGridItemWidthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
        val horizontalLazyGridItemWidth = maxWidth * horizontalLazyGridItemWidthFactor
        val forgottenFavoritesSnapLayoutInfoProvider = remember(forgottenFavoritesLazyGridState) {
            SnapLayoutInfoProvider(
                lazyGridState = forgottenFavoritesLazyGridState,
                positionInLayout = { layoutSize, itemSize ->
                    (layoutSize * horizontalLazyGridItemWidthFactor / 2f - itemSize / 2f)
                }
            )
        }

        val recentActivityGridState = rememberLazyGridState()

        val (showContentFilter) = rememberPreference(ShowContentFilterKey, defaultValue = true)

        if (showNoInternetDialog) {
            ModalBottomSheet(
                onDismissRequest = { showNoInternetDialog = false },
                sheetState = rememberModalBottomSheetState(),
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                NoInternetBottomSheet(
                    onDismiss = { showNoInternetDialog = false },
                    onGoToLibrary = {
                        navController.navigate(Screens.Library.route)
                        showNoInternetDialog = false
                    }
                )
            }
        }

        val (haloHeroVersion) = rememberPreference(HeroImageVersionKey, 0L)
        val (haloHeroAnchor) = rememberPreference(HeroImageAnchorKey, 0.5f)
        val (haloHeroAnchorX) = rememberPreference(HeroImageAnchorXKey, 0.5f)
        val (haloHeroZoom) = rememberPreference(HeroImageZoomKey, 1f)
        val (haloHeroBlur) = rememberPreference(HeroImageBlurKey, 0)
        val (haloHeroBrightness) = rememberPreference(HeroImageBrightnessKey, 0.28f)
        val (haloHeroScrollBlur) = rememberPreference(HeroImageScrollBlurKey, false)
        val (haloFullBleed) = rememberPreference(HeroImageFullBleedKey, true)
        // Without a photo, one of the four built-in lights is the screen. A wallpaper always wins.
        val (haloBackdropId) = rememberPreference(HaloBackdropPresetKey, "")
        val haloBackdropPreset = remember(haloBackdropId) {
            HaloBackdropPreset.fromId(haloBackdropId)
        }

        // The design presets own the proportions of this screen: how much of it the photograph
        // gets, how hard it is dimmed, how wide the margins are and how big the covers run.
        val haloStyle = LocalHaloStyle.current

        // Frosted suggestion cards. They only exist for the Glass preset, where the photograph
        // runs under the feed and a translucent card is the whole point. The numbers are the
        // listener's: three sliders behind the tune icon on the shelf header.
        val (glassFill, onGlassFillChange) = rememberPreference(HaloGlassCardFillKey, 0.18f)
        val (glassCorner, onGlassCornerChange) = rememberPreference(HaloGlassCardCornerKey, 22f)
        val (glassBorder, onGlassBorderChange) = rememberPreference(HaloGlassCardBorderKey, 0.22f)
        val (glassCardsOn, onGlassCardsOnChange) = rememberPreference(HaloGlassCardsKey, true)
        // The Premium panels are opt-in and off by default: the preset stands on its own spacing
        // and rules until the listener asks for cards, and one switch turns all of them off again.
        val (premiumCardsOn, onPremiumCardsOnChange) = rememberPreference(HaloPremiumCardsKey, false)
        val (premiumTint, onPremiumTintChange) = rememberPreference(HaloPremiumCardTintKey, 0.10f)
        // One resolved spec for every glass element on this screen: cards, shelves and, through
        // the same preference keys, the header buttons and the navigation bar.
        val glassSpec = remember(glassFill, glassCorner, glassBorder) {
            HaloGlassSpec(fill = glassFill, corner = glassCorner, edge = glassBorder)
        }
        // Resolved once per preset and toggle change, never per card: every shelf and every cover
        // on the screen reads this single enum.
        val cardStyle = remember(haloStyle.preset, glassCardsOn, premiumCardsOn) {
            when {
                haloStyle.preset == HaloPreset.GLASS && glassCardsOn -> HaloCardStyle.GLASS
                haloStyle.preset == HaloPreset.PREMIUM && premiumCardsOn -> HaloCardStyle.PREMIUM
                else -> HaloCardStyle.PLAIN
            }
        }
        val carded = cardStyle != HaloCardStyle.PLAIN
        var showCardEditor by remember { mutableStateOf(false) }
        val chipEntries = remember(homePage?.chips) {
            homePage?.chips?.map { chip -> chip to chip.title } ?: emptyList()
        }
        // Recomputed only when the track changes, so no shelf allocates a three-item list on every
        // recomposition while the feed scrolls.
        val activeIds = remember(mediaMetadata) {
            setOfNotNull(mediaMetadata?.id, mediaMetadata?.album?.id, mediaMetadata?.playlist?.id)
        }

        val cardEditorAction: (@Composable () -> Unit)? = if (
            haloStyle.preset == HaloPreset.GLASS || haloStyle.preset == HaloPreset.PREMIUM
        ) {
            {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { showCardEditor = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.tune),
                        contentDescription = "Edit cards",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        } else null

        if (showCardEditor) {
            val glassPreset = haloStyle.preset == HaloPreset.GLASS
            AlertDialog(
                onDismissRequest = { showCardEditor = false },
                title = { Text(if (glassPreset) "Glass cards" else "Premium cards") },
                text = {
                    Column {
                        if (glassPreset) {
                            Text(
                                text = "How the glass sits on your wallpaper: the cards, the shelves and the bar at the bottom.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Glass cards", style = MaterialTheme.typography.labelLarge)
                                Switch(
                                    checked = glassCardsOn,
                                    onCheckedChange = onGlassCardsOnChange,
                                )
                            }
                            Text("Frost", style = MaterialTheme.typography.labelMedium)
                            HaloTuningSlider(
                                value = glassFill,
                                range = 0f..0.5f,
                                enabled = glassCardsOn,
                                onChange = onGlassFillChange,
                            )
                            Text("Corner", style = MaterialTheme.typography.labelMedium)
                            HaloTuningSlider(
                                value = glassCorner,
                                range = 8f..34f,
                                enabled = glassCardsOn,
                                onChange = onGlassCornerChange,
                            )
                            Text("Edge", style = MaterialTheme.typography.labelMedium)
                            HaloTuningSlider(
                                value = glassBorder,
                                range = 0f..0.5f,
                                enabled = glassCardsOn,
                                onChange = onGlassBorderChange,
                            )
                        } else {
                            Text(
                                text = "Printed cards, not frosted glass: an opaque warm sheet with an " +
                                    "accent spine down the left edge and a hairline rule across the top. " +
                                    "Off by default, and one switch turns them all off again.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Editorial cards", style = MaterialTheme.typography.labelLarge)
                                Switch(
                                    checked = premiumCardsOn,
                                    onCheckedChange = onPremiumCardsOnChange,
                                )
                            }
                            Text("Accent", style = MaterialTheme.typography.labelMedium)
                            HaloTuningSlider(
                                value = premiumTint,
                                range = 0.04f..0.30f,
                                enabled = premiumCardsOn,
                                onChange = onPremiumTintChange,
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showCardEditor = false }) { Text("Done") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            if (glassPreset) {
                                onGlassFillChange(0.18f)
                                onGlassCornerChange(22f)
                                onGlassBorderChange(0.22f)
                                onGlassCardsOnChange(true)
                            } else {
                                onPremiumTintChange(0.10f)
                            }
                        }
                    ) { Text("Reset") }
                },
            )
        }

        // Recommendations follow the content-language preference: YouTube.home() is requested with
        // the hl/gl taken from it (see App.onCreate), so the songs it returns are already in the
        // language the listener chose. The strip keeps the language visible in its title.
        val (contentLanguage) = rememberPreference(ContentLanguageKey, SYSTEM_DEFAULT)
        val (musicLanguagesRaw) = rememberPreference(MusicLanguagesKey, "")
        // Only real language codes can be shown: SYSTEM_DEFAULT and any stale value fall back to
        // the neutral title instead of leaking a code into the shelf header.
        val recommendationTitle = remember(contentLanguage, musicLanguagesRaw) {
            val languages = MusicLanguages.selected(musicLanguagesRaw, contentLanguage)
            if (languages.isEmpty()) {
                "Recommended for you"
            } else {
                "Recommended · " + MusicLanguages.describe(languages)
            }
        }

        // The photograph is the first impression. Each preset decides how much of the screen it
        // owns (Immersive gives it nearly everything, AMOLED keeps it to a band) and the feed
        // begins where it hands over, so suggestions never crowd the hero.
        val heroHeight = (maxHeight * haloStyle.heroFraction)
            .coerceAtLeast(240.dp)
            .coerceAtMost(maxHeight)
        val heroHeightPx = with(LocalDensity.current) { heroHeight.toPx() }
        // Hero blur follows the list position instead of a timer, so the transition is always
        // tied to what the user is actually doing.
        val heroScrollProgress by remember(heroHeightPx) {
            derivedStateOf {
                if (lazylistState.firstVisibleItemIndex > 0) 1f
                else (lazylistState.firstVisibleItemScrollOffset / heroHeightPx).coerceIn(0f, 1f)
            }
        }
        // Render blur cannot be re-applied on every scrolled pixel without making the feed stutter,
        // so the scroll-driven blur is quantised to a few steps and lives in its own derived state.
        // This screen never reads the raw progress during composition.
        // Re-blurring a full-screen bitmap is the most expensive thing this screen can do, and
        // before Android 12 it runs on the CPU. Where the platform cannot afford it the scroll
        // blur is skipped so the feed keeps its frames; the still blur setting stays untouched.
        val canScrollBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        // The soft copy of the wallpaper is a plain on/off, not a value tied to the scroll. A blur
        // step that followed the list meant the wallpaper recomposed and decoded a new bitmap in
        // the middle of a fling, which is the worst moment for it. It is now prepared once.
        val softWallpaperWhileScrolling = haloHeroScrollBlur && canScrollBlur
        val heroBottom = if (maxHeight > 0.dp) {
            (heroHeight / maxHeight).coerceIn(0.35f, 0.9f)
        } else {
            0.6f
        }

        // Both scrims used to be rebuilt inside Modifier.background on every recomposition of
        // the feed; remembering them per geometry takes those allocations out of scrolling.
        val surfaceColor = MaterialTheme.colorScheme.surface
        val heroScrim = remember(haloFullBleed, heroBottom, surfaceColor) {
            if (haloFullBleed) {
                // Surface-tinted rather than black, so the wrap works in light and dark themes;
                // the photo stays visible all the way down.
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    (heroBottom * 0.82f).coerceAtLeast(0.08f) to Color.Transparent,
                    heroBottom to surfaceColor.copy(alpha = 0.30f),
                    (heroBottom + 0.18f).coerceAtMost(1f) to surfaceColor.copy(alpha = 0.56f),
                    1f to surfaceColor.copy(alpha = 0.64f),
                )
            } else {
                Brush.verticalGradient(
                    0f to Color.Transparent,
                    heroBottom * 0.64f to Color.Transparent,
                    heroBottom to surfaceColor,
                    1f to surfaceColor,
                )
            }
        }
        // Without a photo there is now a lit page behind the feed, so the veil only has to keep
        // the header and the rows readable. It is not allowed to cover the light.
        val presetScrim = remember(heroBottom, surfaceColor) {
            // Lighter than the veil over a photo: the chosen light has to stay visible and keep
            // moving under it, so the page reads as light, not as a flat wash.
            Brush.verticalGradient(
                0f to surfaceColor.copy(alpha = 0.18f),
                (heroBottom * 0.55f).coerceAtLeast(0.10f) to Color.Transparent,
                heroBottom to surfaceColor.copy(alpha = 0.18f),
                1f to surfaceColor.copy(alpha = 0.62f),
            )
        }

        // The whole backdrop - photo, scrim and ink - is painted into a single cached layer.
        // Without that layer the feed scrolling above it forced Compose to draw the full-screen
        // photo and both gradients again on every frame, which is a large part of what made the
        // home list feel like it was dragging behind the finger.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(),
        ) {
            if (haloHeroVersion > 0L) {
                // The wallpaper is the screen, not a card inside it: edge to edge, behind the feed.
                HaloFeedWallpaper(
                    version = haloHeroVersion,
                    anchor = haloHeroAnchor,
                    anchorX = haloHeroAnchorX,
                    zoom = haloHeroZoom,
                    baseBlur = haloHeroBlur,
                    softWhileScrolling = softWallpaperWhileScrolling,
                    // The preset sets the floor and the slider only nudges it, so a photo that was
                    // already dimmed by an old default no longer swallows the image.
                    darkness = (haloHeroBrightness * 0.5f + haloStyle.heroDarkness)
                        .coerceAtMost(0.66f),
                )
                // Two ways to hand the photo over to the feed. Full bleed (the default) keeps it
                // visible behind the rows under a dark scrim, so the wallpaper stays the screen;
                // turning the setting off fades it into the page colour instead.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(heroScrim)
                )
            } else {
                // No wallpaper picked yet: one of the four built-in lights carries the page, so
                // the home never opens on flat black before a photo is chosen.
                HaloPresetBackdrop(
                    preset = haloBackdropPreset,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(presetScrim)
                )
            }
        }

        // First open after install: one question about the look, then never again.
        val (firstLookDone, onFirstLookDone) = rememberPreference(HaloLookPickedKey, false)
        val (firstLookName, onFirstLookName) = rememberPreference(HaloPresetKey, HaloPreset.PREMIUM.name)
        if (!firstLookDone) {
            HaloFirstLookDialog(
                selected = runCatching { HaloPreset.valueOf(firstLookName) }.getOrDefault(HaloPreset.PREMIUM),
                onPick = { option ->
                    onFirstLookName(option.name)
                    onFirstLookDone(true)
                },
                onSkip = { onFirstLookDone(true) },
            )
        }

        LazyColumn(
            state = lazylistState,
            contentPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
        ) {
            item(key = "halo_hero") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(heroHeight),
                ) {
                    HaloHomeHeader(
                        // A lambda, not a value: the header fades through a graphics layer instead
                        // of recomposing on every scrolled frame.
                        scrollProgress = { heroScrollProgress },
                        onCustomize = { navController.navigate("settings/appearance/personalize") },
                        // The filled dice tile that used to float over the feed is gone; the same
                        // random pick is now a quiet icon beside the palette button.
                        onSurprise = {
                            if (!isListenTogetherGuest) {
                                scope.launch {
                                    when (val randomItem = viewModel.getRandomItem()) {
                                        is SongItem -> playerConnection.playQueue(
                                            YouTubeQueue(
                                                title = randomItem.title,
                                                endpoint = randomItem.endpoint
                                                    ?: WatchEndpoint(videoId = randomItem.id),
                                                preloadItem = randomItem.toMediaMetadata(),
                                                context = context,
                                            )
                                        )

                                        is AlbumItem -> navController.navigate("album/${randomItem.id}")
                                        is ArtistItem -> navController.navigate("artist/${randomItem.id}")
                                        is PlaylistItem -> navController.navigate("online_playlist/${randomItem.id}")
                                        null -> Unit
                                    }
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )

                    // Filters live on the photograph itself, right above the feed, so the first
                    // thing on the screen is still the wallpaper rather than a wall of titles.
                    if (chipEntries.isNotEmpty() && showContentFilter) {
                        ChipsRow(
                            chips = chipEntries,
                            currentValue = selectedChip,
                            onValueUpdate = {
                                viewModel.toggleChip(it)
                            },
                            containerColor = Color.White.copy(alpha = 0.12f),
                            modifier = Modifier.padding(bottom = 2.dp),
                        )
                    }
                }
            }

            val hiddenShelves = HomeShelves.parseHidden(homeShelvesHidden)
            HomeShelves.parseOrder(homeShelvesOrder).forEach { shelf ->
                if (shelf in hiddenShelves) return@forEach
                when (shelf) {
                    HomeShelves.RECOMMENDED -> {
            // One compact shelf, right under the hero: small covers, more per screen, and the rest
            // is a swipe away. The wordy header above was trimmed to make the room for it.
            if (selectedChip == null && !recommendedForYou.isNullOrEmpty()) {
                item(key = "halo_recommended_shelf") {
                    HaloSuggestionShelf(
                        title = recommendationTitle,
                        entries = recommendedForYou.orEmpty(),
                        cardStyle = cardStyle,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        gutter = haloStyle.gutter,
                        shelfCard = haloStyle.shelfCard,
                        activeIds = activeIds,
                        isPlaying = isPlaying,
                        trailing = cardEditorAction,
                        modifier = Modifier,
                        onItemClick = { item ->
                            when (item) {
                                is SongItem -> {
                                    if (!isListenTogetherGuest) {
                                        if (mediaMetadata?.id == item.id) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                YouTubeQueue(
                                                    title = item.title,
                                                    endpoint = item.endpoint
                                                        ?: WatchEndpoint(videoId = item.id),
                                                    preloadItem = item.toMediaMetadata(),
                                                    context = context,
                                                )
                                            )
                                        }
                                    }
                                }

                                is AlbumItem -> navController.navigate("album/${item.id}")
                                is ArtistItem -> navController.navigate("artist/${item.id}")
                                is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                            }
                        },
                        onItemLongClick = { item ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                when (item) {
                                    is SongItem -> YouTubeSongMenu(
                                        song = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )

                                    is AlbumItem -> YouTubeAlbumMenu(
                                        albumItem = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )

                                    is ArtistItem -> YouTubeArtistMenu(
                                        artist = item,
                                        onDismiss = menuState::dismiss,
                                    )

                                    is PlaylistItem -> YouTubePlaylistMenu(
                                        playlist = item,
                                        navController = navController,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    )
                }
            }

                    }

                    HomeShelves.ACTIVITY -> {
            // The personal row: neighbours of the songs this listener actually plays. It is
            // built from play history, so it only appears once there is history to learn from.
            if (selectedChip == null && !activitySongs.isNullOrEmpty()) {
                item(key = "halo_activity_shelf") {
                    val shelfTitle = "Because you've been listening"
                    HaloSuggestionShelf(
                        title = shelfTitle,
                        entries = activitySongs.orEmpty(),
                        cardStyle = cardStyle,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        gutter = haloStyle.gutter,
                        shelfCard = haloStyle.shelfCard,
                        activeIds = activeIds,
                        isPlaying = isPlaying,
                        modifier = Modifier.maniacReveal(1),
                        onPlayAll = {
                            val queueItems = activitySongs.orEmpty().map { it.toMediaMetadata() }
                            if (queueItems.isNotEmpty()) {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = shelfTitle,
                                        items = queueItems.map { it.toMediaItem() },
                                    )
                                )
                            }
                        },
                        onItemClick = { item ->
                            val song = item as? SongItem
                            if (song != null && !isListenTogetherGuest) {
                                if (mediaMetadata?.id == song.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        YouTubeQueue(
                                            title = song.title,
                                            endpoint = song.endpoint
                                                ?: WatchEndpoint(videoId = song.id),
                                            preloadItem = song.toMediaMetadata(),
                                            context = context,
                                        )
                                    )
                                }
                            }
                        },
                        onItemLongClick = { item ->
                            val song = item as? SongItem
                            if (song != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    YouTubeSongMenu(
                                        song = song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    )
                }
            }

                    }

                    HomeShelves.KANNADA -> {
            // Kannada is its own shelf, in the same glass tray as the recommendation shelf. The
            // extra language shelf adds a second language; it never stands in for this one.
            if (selectedChip == null && !kannadaSongs.isNullOrEmpty()) {
                item(key = "halo_kannada_shelf") {
                    val shelfTitle = stringResource(R.string.kannada_songs)
                    HaloSuggestionShelf(
                        title = shelfTitle,
                        entries = kannadaSongs.orEmpty(),
                        cardStyle = cardStyle,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        gutter = haloStyle.gutter,
                        shelfCard = haloStyle.shelfCard,
                        activeIds = activeIds,
                        isPlaying = isPlaying,
                        modifier = Modifier.maniacReveal(2),
                        onPlayAll = {
                            val queueItems = kannadaSongs.orEmpty().map { it.toMediaMetadata() }
                            if (queueItems.isNotEmpty()) {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = shelfTitle,
                                        items = queueItems.map { it.toMediaItem() },
                                    )
                                )
                            }
                        },
                        onItemClick = { item ->
                            val song = item as? SongItem
                            if (song != null && !isListenTogetherGuest) {
                                if (mediaMetadata?.id == song.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        YouTubeQueue(
                                            title = song.title,
                                            endpoint = song.endpoint
                                                ?: WatchEndpoint(videoId = song.id),
                                            preloadItem = song.toMediaMetadata(),
                                            context = context,
                                        )
                                    )
                                }
                            }
                        },
                        onItemLongClick = { item ->
                            val song = item as? SongItem
                            if (song != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    YouTubeSongMenu(
                                        song = song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    )
                }
            }

                    }

                    HomeShelves.LANGUAGE -> {
            // The extra language shelf sits beside Kannada in the same tray, so the two read as
            // one pair of language rows instead of a single row that swapped languages.
            if (selectedChip == null && !languageShelfSongs.isNullOrEmpty()) {
                item(key = "halo_language_shelf") {
                    HaloSuggestionShelf(
                        title = languageShelfTitle,
                        entries = languageShelfSongs.orEmpty(),
                        cardStyle = cardStyle,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        gutter = haloStyle.gutter,
                        shelfCard = haloStyle.shelfCard,
                        activeIds = activeIds,
                        isPlaying = isPlaying,
                        modifier = Modifier.maniacReveal(3),
                        onPlayAll = {
                            val queueItems = languageShelfSongs.orEmpty().map { it.toMediaMetadata() }
                            if (queueItems.isNotEmpty()) {
                                playerConnection.playQueue(
                                    ListQueue(
                                        title = languageShelfTitle,
                                        items = queueItems.map { it.toMediaItem() },
                                    )
                                )
                            }
                        },
                        onItemClick = { item ->
                            val song = item as? SongItem
                            if (song != null && !isListenTogetherGuest) {
                                if (mediaMetadata?.id == song.id) {
                                    playerConnection.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        YouTubeQueue(
                                            title = song.title,
                                            endpoint = song.endpoint
                                                ?: WatchEndpoint(videoId = song.id),
                                            preloadItem = song.toMediaMetadata(),
                                            context = context,
                                        )
                                    )
                                }
                            }
                        },
                        onItemLongClick = { item ->
                            val song = item as? SongItem
                            if (song != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    YouTubeSongMenu(
                                        song = song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        },
                    )
                }
            }

                    }

                    HomeShelves.RECENT_ACTIVITY -> {
            if (selectedChip == null && showRecentActivity && isLoggedIn && !recentActivity.isNullOrEmpty()) {
                item {
                    LazyHorizontalGrid(
                        state = recentActivityGridState,
                        rows = GridCells.Fixed(4),
                        flingBehavior = rememberSnapFlingBehavior(recentActivityGridState),
                        contentPadding = WindowInsets.systemBars
                            .only(WindowInsetsSides.Horizontal)
                            .asPaddingValues(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp * 4)
                            .padding(6.dp)
                    ) {
                        items(
                            items = recentActivity!!,
                            key = { it.id }
                        ) { item ->
                            YouTubeCardItem(
                                item,
                                isPlaying = isPlaying,
                                isActive = when (item.type) {
                                    PLAYLIST -> mediaMetadata?.playlist?.id == item.id
                                    ALBUM -> mediaMetadata?.album?.id == item.id
                                    ARTIST -> false
                                },
                                onClick = {
                                    when (item.type) {
                                        PLAYLIST -> navController.navigate("online_playlist/${item.id}")
                                        ALBUM -> navController.navigate("album/${item.id}")
                                        ARTIST -> navController.navigate("artist/${item.id}")
                                    }
                                }
                            )
                        }
                    }
                }
            }

                    }

                    HomeShelves.PLAYLISTS -> {
            // Playlists used to be two taps deep behind the Library. A shelf on the start screen
            // puts them beside the recommendations, and the title opens the full list.
            if (selectedChip == null && homePlaylists.isNotEmpty()) {
                item(key = "halo_playlists_shelf") {
                    HaloPlaylistsShelf(
                        playlists = homePlaylists.take(14),
                        cardStyle = cardStyle,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        gutter = haloStyle.gutter,
                        shelfCard = haloStyle.shelfCard,
                        activePlaylistId = mediaMetadata?.playlist?.id,
                        isPlaying = isPlaying,
                        onOpenAll = { navController.navigate("library_playlists") },
                        onItemClick = { playlist ->
                            navController.navigate("local_playlist/${playlist.playlist.id}")
                        },
                        onItemLongClick = { playlist ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                PlaylistMenu(
                                    playlist = playlist,
                                    navController = navController,
                                    coroutineScope = scope,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    )
                }
            }
                    }

                    HomeShelves.SPEED_DIAL -> {
            speedDialItems.takeIf { it.isNotEmpty() }?.let { items ->
                item(key = "speed_dial_shelf") {
                    // This used to be a HorizontalPager with its own rows and a row of page dots,
                    // nested inside the feed's LazyColumn. One row of the same tiles does the same
                    // job with a single scroll axis and none of the chrome, which is calmer to look
                    // at and cheaper to scroll.
                    Column(modifier = Modifier) {
                        NavigationTitle(title = stringResource(R.string.speed_dial))
                        LazyRow(
                            contentPadding = PaddingValues(
                                horizontal = if (carded) 10.dp else haloStyle.gutter
                            ),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.haloShelfSurface(
                                style = cardStyle,
                                spec = glassSpec,
                                premiumTint = premiumTint,
                                gutter = haloStyle.gutter,
                            ),
                        ) {
                            items(items, key = { it.id }) { item ->
                                Box(
                                    modifier = Modifier
                                        .width(haloStyle.shelfCard + 8.dp)
                                        .height(haloStyle.shelfCard + 8.dp)
                                        .combinedClickable(
                                            onClick = {
                                                when (item) {
                                                    is SongItem -> {
                                                        if (!isListenTogetherGuest) {
                                                            if (mediaMetadata?.id == item.id) {
                                                                playerConnection.togglePlayPause()
                                                            } else {
                                                                playerConnection.playQueue(
                                                                    YouTubeQueue(
                                                                        title = item.title,
                                                                        endpoint = item.endpoint
                                                                            ?: WatchEndpoint(
                                                                                videoId = item.id,
                                                                            ),
                                                                        preloadItem = item.toMediaMetadata(),
                                                                        context = context
                                                                    )
                                                                )
                                                            }
                                                        }
                                                    }

                                                    is AlbumItem -> navController.navigate("album/${item.id}")
                                                    is PlaylistItem -> navController.navigate("online_playlist/${item.id}")
                                                    is ArtistItem -> navController.navigate("artist/${item.id}")
                                                }
                                            },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                menuState.show {
                                                    when (item) {
                                                        is SongItem -> YouTubeSongMenu(
                                                            song = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )

                                                        is AlbumItem -> YouTubeAlbumMenu(
                                                            albumItem = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )

                                                        is ArtistItem -> YouTubeArtistMenu(
                                                            artist = item,
                                                            onDismiss = menuState::dismiss,
                                                        )

                                                        is PlaylistItem -> YouTubePlaylistMenu(
                                                            playlist = item,
                                                            coroutineScope = scope,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss
                                                        )
                                                    }
                                                }
                                            }
                                        ),
                                ) {
                                    SpeedDialGridItem(
                                        item = item,
                                        videoThumbnailSize = false,
                                        isActive = item.id in activeIds,
                                        isPlaying = isPlaying,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
                    }
                }
            }

            if (isLoading && homePage?.chips.isNullOrEmpty() && showContentFilter) {
                item(key = "chips_shimmer") {
                    ShimmerHost(Modifier) {
                        LazyRow(
                            contentPadding =
                                WindowInsets.systemBars
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            items(5) {
                                TextPlaceholder(
                                    height = 30.dp,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.width(72.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (selectedChip == null) {
                forgottenFavorites?.takeIf { it.isNotEmpty() }?.let { forgottenFavorites ->
                    item {
                        NavigationTitle(
                            title = stringResource(R.string.forgotten_favorites),
                            modifier = Modifier
                        )
                    }

                    item {
                        val rows = min(4, forgottenFavorites.size)
                        LazyHorizontalGrid(
                            state = forgottenFavoritesLazyGridState,
                            rows = GridCells.Fixed(rows),
                            flingBehavior = rememberSnapFlingBehavior(
                                forgottenFavoritesSnapLayoutInfoProvider
                            ),
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ListItemHeight * rows)
                        ) {
                            items(
                                items = forgottenFavorites,
                                key = { it.id }
                            ) { originalSong ->
                                val song by database.song(originalSong.id)
                                    .collectAsState(initial = originalSong)

                                SongListItem(
                                    song = song!!,
                                    showInLibraryIcon = true,
                                    isActive = song!!.id == mediaMetadata?.id,
                                    isPlaying = isPlaying,
                                    isSwipeable = false,
                                    modifier = Modifier
                                        .width(horizontalLazyGridItemWidth)
                                        .combinedClickable(onClick = {
                                            if (song!!.id == mediaMetadata?.id) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    YouTubeQueue.radio(
                                                        title = song!!.song.title,
                                                        song = song!!.toMediaMetadata(),
                                                        context = context
                                                    )
                                                )
                                            }
                                        }, onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                SongMenu(
                                                    originalSong = song!!,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss
                                                )
                                            }
                                        })
                                )
                            }
                        }
                    }
                }

                keepListening?.takeIf { it.isNotEmpty() }?.let { keepListening ->
                    item {
                        NavigationTitle(
                            title = stringResource(R.string.keep_listening),
                            modifier = Modifier
                        )
                    }

                    item {
                        val rows = if (keepListening.size > 6) 2 else 1
                        LazyHorizontalGrid(
                            state = rememberLazyGridState(),
                            rows = GridCells.Fixed(rows),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height((GridThumbnailHeight + 24.dp + with(LocalDensity.current) {
                                    MaterialTheme.typography.bodyLarge.lineHeight.toDp() * 2 + MaterialTheme.typography.bodyMedium.lineHeight.toDp() * 2
                                }) * rows)
                        ) {
                            items(keepListening) { keepItem ->
                                // Keep listening is a row, not a single result: playing from it
                                // queues the rest of the row, starting at the cover that was
                                // tapped instead of leaving the player with one lonely song.
                                localGridItem(keepItem) {
                                    val shelf = keepListening.filterIsInstance<Song>()
                                    val queue = shelf.map { it.toMediaItem() }
                                    val start = shelf.indexOfFirst { it.id == keepItem.id }
                                        .coerceAtLeast(0)
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = context.getString(R.string.keep_listening),
                                            items = queue.drop(start) + queue.take(start),
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                dailyDiscover?.takeIf { it.isNotEmpty() }?.let { discoverList ->
                    item(key = "daily_discover_title") {
                        val title = stringResource(R.string.your_daily_discover)
                        NavigationTitle(
                            title = title,
                            onPlayAllClick = {
                                val queueItems =
                                    discoverList.mapNotNull {
                                        (it.recommendation as? SongItem)?.toMediaMetadata()
                                    }

                                if (queueItems.isNotEmpty()) {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = title,
                                            items = queueItems.map { it.toMediaItem() },
                                        ),
                                    )
                                }
                            },
                        )
                    }

                    item(key = "daily_discover_content") {
                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(340.dp)
                                    .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val carouselState = rememberCarouselState { discoverList.size }
                            HorizontalMultiBrowseCarousel(
                                state = carouselState,
                                preferredItemWidth = 320.dp,
                                itemSpacing = 16.dp,
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(320.dp),
                            ) { i ->
                                val item = discoverList[i]
                                DailyDiscoverCard(
                                    dailyDiscover = item,
                                    onClick = {
                                        if (!isListenTogetherGuest) {
                                            val song = item.recommendation as? SongItem
                                            val mediaMetadata = song?.toMediaMetadata()
                                            if (mediaMetadata != null) {
                                                playerConnection.playQueue(
                                                    YouTubeQueue(
                                                        title = song.title,
                                                        endpoint = song.endpoint
                                                            ?: WatchEndpoint(videoId = song.id),
                                                        preloadItem = mediaMetadata,
                                                        context = context
                                                    )
                                                )
                                            }
                                        }
                                    },
                                    navController = navController,
                                    modifier = Modifier.maskClip(MaterialTheme.shapes.extraLarge),
                                )
                            }
                        }
                    }
                }
            }

            communityPlaylists?.takeIf { it.isNotEmpty() }?.let { playlists ->
                item(key = "community_playlists_title") {
                    NavigationTitle(
                        title = stringResource(R.string.from_the_community),
                        modifier = Modifier,
                    )
                }

                item(key = "community_playlists_content") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = if (carded) 10.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .haloShelfSurface(
                                style = cardStyle,
                                spec = glassSpec,
                                premiumTint = premiumTint,
                                gutter = haloStyle.gutter,
                            )
                    ) {
                        items(playlists) { item ->
                            CommunityPlaylistCard(
                                item = item,
                                isActive = mediaMetadata?.playlist?.id == item.playlist.id,
                                currentSongId = mediaMetadata?.id,
                                isPlaying = isPlaying,
                                navController = navController,
                                onCardClick = {
                                    navController.navigate("online_playlist/${item.playlist.id}")
                                },
                                onCardLongClick = {
                                    menuState.show {
                                        YouTubePlaylistMenu(
                                            playlist = item.playlist,
                                            navController = navController,
                                            coroutineScope = scope,
                                            onDismiss = menuState::dismiss,
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }

            if (selectedChip == null) {
                similarRecommendations?.forEach {
                    item {
                        NavigationTitle(
                            label = stringResource(R.string.similar_to),
                            title = it.title.title,
                            thumbnail = it.title.thumbnailUrl?.let { thumbnailUrl ->
                                {
                                    val shape =
                                        if (it.title is Artist) CircleShape else RoundedCornerShape(
                                            ThumbnailCornerRadius
                                        )
                                    AsyncImage(
                                        model = thumbnailUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(ListThumbnailSize)
                                            .clip(shape)
                                            .aspectRatio(1f)
                                    )
                                }
                            },
                            onClick = {
                                when (it.title) {
                                    is Song -> navController.navigate("album/${it.title.album!!.id}")
                                    is Album -> navController.navigate("album/${it.title.id}")
                                    is Artist -> navController.navigate("artist/${it.title.id}")
                                    is Playlist -> {}
                                }
                            },
                            modifier = Modifier
                        )
                    }

                    item {
                        LazyRow(
                            contentPadding = WindowInsets.systemBars
                                .only(WindowInsetsSides.Horizontal)
                                .asPaddingValues(),
                            modifier = Modifier
                                .haloShelfSurface(
                                    style = cardStyle,
                                    spec = glassSpec,
                                    premiumTint = premiumTint,
                                    gutter = haloStyle.gutter,
                                )
                        ) {
                            items(it.items) { item ->
                                ytGridItem(item)
                            }
                        }
                    }
                }
            }

            homePage?.sections?.forEach { section ->
                val hasOnlyVideos = section.items.all { it is SongItem && it.isVideoSong }
                val isYouTubePlaylists =
                    section.items.all { it is PlaylistItem && it.id.startsWith("RDCLAK5") }
                val isNewReleaseAlbums =
                    section.endpoint?.browseId?.startsWith("FEmusic_new_releases")
                val isMixesForYou = section.endpoint?.browseId?.startsWith("FEmusic_mixed_for_you")
                val isCharts = section.endpoint?.browseId?.startsWith("FEmusic_charts")
                val isLibrary = section.endpoint?.browseId?.startsWith("FEmusic_library")
                val isListenAgain = section.endpoint?.browseId?.startsWith("FEmusic_listen_again")
                item {
                    NavigationTitle(
                        title = section.title,
                        label = section.label,
                        enabledOnclick = !hasOnlyVideos,
                        thumbnail = section.thumbnail?.let { thumbnailUrl ->
                            {
                                val shape =
                                    if (section.endpoint?.isArtistEndpoint == true) CircleShape
                                    else RoundedCornerShape(ThumbnailCornerRadius)
                                AsyncImage(
                                    model = thumbnailUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(ListThumbnailSize)
                                        .clip(shape)
                                        .aspectRatio(1f)
                                )
                            }
                        },
                        onClick = section.endpoint?.let { endpoint ->
                            {
                                when {
                                    endpoint.browseId.isNotEmpty() && (endpoint.isArtistEndpoint || endpoint.isProfile) -> navController.navigate(
                                        "artist/${endpoint.browseId}"
                                    )

                                    endpoint.params != null && (isNewReleaseAlbums == true) -> navController.navigate(
                                        "new_release"
                                    )

                                    endpoint.params != null && (isLibrary == true) -> navController.navigate(
                                        "library"
                                    )

                                    endpoint.params != null && (isMixesForYou == true || isCharts == true || isListenAgain == true) -> navController.navigate(
                                        "browse/${endpoint.browseId}?params=${endpoint.params}?title=${section.title}"
                                    )

                                    endpoint.params != null && (isYouTubePlaylists) -> navController.navigate(
                                        "mood_and_genres"
                                    )

                                    else -> navController.navigate("youtube_browse/${endpoint.browseId}?params=${endpoint.params}")
                                }
                            }
                        },
                        onPlayAllClickEnable = section.watchEndpoint != null,
                        onPlayAllClick = {
                            val initialSongs = section.items
                                .filterIsInstance<SongItem>()
                                .map { it.toMediaMetadata() }
                            section.watchEndpoint.let { watchEndpoint ->
                                playerConnection.playQueue(
                                    YouTubeQueue(
                                        title = section.title,
                                        endpoint = WatchEndpoint(watchEndpoint?.videoId),
                                        preloadItem = null,
                                        initialItems = initialSongs,
                                        context = context,
                                        radioQueue = false
                                    )
                                )
                            }
                        },
                        modifier = Modifier
                    )
                }

                item {
                    when (section.sectionType) {
                        HomePage.SectionType.LIST -> {
                            LazyRow(
                                contentPadding = WindowInsets.systemBars
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues(),
                                modifier = Modifier
                            ) {
                                items(section.items) { item ->
                                    ytGridItem(item)
                                }
                            }
                        }

                        HomePage.SectionType.GRID -> {
                            LazyRow(
                                contentPadding = WindowInsets.systemBars
                                    .only(WindowInsetsSides.Horizontal)
                                    .asPaddingValues(),
                                modifier = Modifier
                            ) {
                                items(section.items) { item ->
                                    ytGridItem(item)
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    ShimmerHost(
                        modifier = Modifier
                    ) {
                        TextPlaceholder(
                            height = 36.dp,
                            modifier = Modifier
                                .padding(12.dp)
                                .width(250.dp),
                        )
                        LazyRow {
                            items(4) {
                                GridItemPlaceHolder()
                            }
                        }
                    }
                }
            }
        }

        Indicator(
            isRefreshing = isRefreshing,
            state = pullRefreshState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
        )
    }
}

/**
 * One cover in a suggestion shelf. In the Glass preset the cover and its caption sit inside a
 * frosted panel, so the wallpaper reads through the shelf instead of being cut off by a stack of
 * opaque tiles. Fill, corner and edge come from [HaloGlassSpec], the same spec the shelves, the
 * header buttons and the navigation bar use.
 */
@Composable
private fun HaloRecommendationCard(
    size: Dp,
    item: YTItem,
    cardStyle: HaloCardStyle,
    isActive: Boolean,
    isPlaying: Boolean,
    glassSpec: HaloGlassSpec,
    premiumTint: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    // Remembered per entry: joining the artist names on every scrolled frame was one of the small
    // allocations that added up while a shelf moved.
    val subtitle = remember(item) {
        when (item) {
            is SongItem -> item.artists.joinToString { it.name }
            is AlbumItem -> item.artists.orEmpty().joinToString { it.name }
            is ArtistItem -> "Artist"
            is PlaylistItem -> item.author?.name.orEmpty()
        }
    }

    val style = LocalHaloStyle.current
    // Crossfade off, request cached per entry: the default fade animation made every cover that
    // entered the viewport animate for 100ms while the shelf was already moving, which is exactly
    // the sort of work that shows up as a stutter during a fast flick.
    val context = LocalContext.current
    val imageRequest = remember(item) {
        ImageRequest.Builder(context)
            .data(item.thumbnail)
            .crossfade(false)
            .build()
    }

    Column(
        modifier = Modifier
            .width(size)
            .then(
                when (cardStyle) {
                    HaloCardStyle.PLAIN -> Modifier
                    // Premium paints one printed sheet per shelf, so the covers lying on it stay
                    // unpanelled instead of stacking a second sheet (and a second spine) on top.
                    HaloCardStyle.PREMIUM -> Modifier
                    HaloCardStyle.GLASS -> Modifier
                        .haloCard(HaloCardStyle.GLASS, glassSpec, premiumTint)
                        .padding(6.dp)
                }
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .then(
                    if (style.hairlineBorder) {
                        Modifier.border(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                            shape = MaterialTheme.shapes.medium,
                        )
                    } else Modifier
                ),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (isPlaying) R.drawable.pause else R.drawable.play
                        ),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = item.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * One suggestion shelf: a title, then one row of covers inside a frosted tray in the Glass preset.
 * Title and row are a single lazy item, so the feed juggles one item per shelf instead of two.
 */
@Composable
private fun HaloSuggestionShelf(
    title: String,
    entries: List<YTItem>,
    cardStyle: HaloCardStyle,
    glassSpec: HaloGlassSpec,
    premiumTint: Float,
    gutter: Dp,
    shelfCard: Dp,
    activeIds: Set<String>,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    onPlayAll: (() -> Unit)? = null,
    onItemClick: (YTItem) -> Unit,
    onItemLongClick: (YTItem) -> Unit,
) {
    val carded = cardStyle != HaloCardStyle.PLAIN
    val shelfRowState = rememberLazyListState()
    val row: @Composable () -> Unit = {
        LazyRow(
            state = shelfRowState,
            contentPadding = PaddingValues(horizontal = if (carded) 10.dp else gutter),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(entries, key = { _, entry -> entry.id }) { index, entry ->
                // Maniac mode turns the row into a coverflow: the card at the middle of the
                // viewport stays flat, the ones leaving either edge tilt away and dim.
                Box(modifier = Modifier.maniacCoverflow(shelfRowState, index)) {
                    HaloRecommendationCard(
                        size = shelfCard,
                        item = entry,
                        cardStyle = cardStyle,
                        isActive = entry.id in activeIds,
                        isPlaying = isPlaying,
                        glassSpec = glassSpec,
                        premiumTint = premiumTint,
                        onClick = { onItemClick(entry) },
                        onLongClick = { onItemLongClick(entry) },
                    )
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        NavigationTitle(
            title = title,
            trailing = trailing,
            onPlayAllClick = onPlayAll,
        )
        HaloGlassTray(
            spec = glassSpec,
            style = cardStyle,
            premiumTint = premiumTint,
            modifier = if (carded) {
                Modifier
                    .padding(horizontal = gutter)
                    .padding(top = 2.dp)
            } else {
                Modifier
            },
        ) { row() }
    }
}

/**
 * The playlists shelf: the same cover row as a suggestion shelf, filled from the local database.
 * A tap opens the playlist; a long press opens its menu. The header opens the full list, so this
 * shelf is both a shortcut and a door.
 */
@Composable
private fun HaloPlaylistsShelf(
    playlists: List<Playlist>,
    cardStyle: HaloCardStyle,
    glassSpec: HaloGlassSpec,
    premiumTint: Float,
    gutter: Dp,
    shelfCard: Dp,
    activePlaylistId: String?,
    isPlaying: Boolean,
    onOpenAll: () -> Unit,
    onItemClick: (Playlist) -> Unit,
    onItemLongClick: (Playlist) -> Unit,
) {
    val carded = cardStyle != HaloCardStyle.PLAIN
    Column(modifier = Modifier.fillMaxWidth()) {
        NavigationTitle(
            title = "Your playlists",
            onClick = onOpenAll,
        )
        HaloGlassTray(
            spec = glassSpec,
            style = cardStyle,
            premiumTint = premiumTint,
            modifier = if (carded) {
                Modifier
                    .padding(horizontal = gutter)
                    .padding(top = 2.dp)
            } else {
                Modifier
            },
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = if (carded) 10.dp else gutter),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(playlists, key = { it.playlist.id }) { playlist ->
                    val active = playlist.playlist.id == activePlaylistId
                    Column(
                        modifier = Modifier
                            .width(shelfCard)
                            .combinedClickable(
                                onClick = { onItemClick(playlist) },
                                onLongClick = { onItemLongClick(playlist) },
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            AsyncImage(
                                model = playlist.thumbnails.firstOrNull(),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(
                                            if (isPlaying) R.drawable.pause else R.drawable.play
                                        ),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        Text(
                            text = playlist.playlist.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (playlist.songCount == 1) "1 song"
                            else "${playlist.songCount} songs",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * A slider that keeps its own value while the finger is down and writes the preference once, on
 * release. The card editor sits on top of a live feed, and writing a DataStore preference on every
 * drag frame recomposed the whole screen dozens of times a second.
 */
@Composable
private fun HaloTuningSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    enabled: Boolean,
    onChange: (Float) -> Unit,
) {
    var local by remember(value) { mutableStateOf(value) }
    Slider(
        value = local.coerceIn(range.start, range.endInclusive),
        onValueChange = { local = it },
        onValueChangeFinished = { onChange(local) },
        valueRange = range,
        enabled = enabled,
    )
}
