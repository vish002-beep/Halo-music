@file:Suppress("NAME_SHADOWING")

package com.maloy.muzza.ui.screens

import androidx.compose.material3.TopAppBarDefaults
import com.maloy.muzza.ui.halo.HaloTopAppBar

import android.annotation.SuppressLint
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.compose.ui.util.fastSumBy
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.media3.exoplayer.offline.DownloadService
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.maloy.muzza.LocalDatabase
import com.maloy.muzza.LocalDownloadUtil
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.constants.AlbumThumbnailSize
import com.maloy.muzza.constants.ThumbnailCornerRadius
import com.maloy.muzza.db.entities.Album
import com.maloy.muzza.extensions.toMediaItem
import com.maloy.muzza.extensions.togglePlayPause
import com.maloy.muzza.playback.ExoDownloadService
import com.maloy.muzza.playback.queues.ListQueue
import com.maloy.muzza.ui.component.AutoResizeText
import com.maloy.muzza.ui.component.DefaultDialog
import com.maloy.muzza.ui.component.FontSizeRange
import com.maloy.muzza.ui.component.HideOnScrollFAB
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.component.LazyColumnScrollbar
import com.maloy.muzza.ui.component.LocalMenuState
import com.maloy.muzza.ui.component.NavigationTitle
import com.maloy.muzza.ui.component.SongListItem
import com.maloy.muzza.ui.component.YouTubeGridItem
import com.maloy.muzza.ui.component.shimmer.ButtonRowPlaceHolder
import com.maloy.muzza.ui.component.shimmer.ListItemPlaceHolder
import com.maloy.muzza.ui.component.shimmer.PlaylistAlbumItemPlaceHolder
import com.maloy.muzza.ui.component.shimmer.ShimmerHost
import com.maloy.muzza.ui.component.shimmer.TextPlaceholder
import com.maloy.muzza.ui.menu.AlbumMenu
import com.maloy.muzza.ui.menu.SongMenu
import com.maloy.muzza.ui.menu.SongSelectionMenu
import com.maloy.muzza.ui.menu.YouTubeAlbumMenu
import com.maloy.muzza.ui.utils.backToMain
import com.maloy.muzza.ui.utils.resize
import com.maloy.muzza.utils.isInternetAvailable
import com.maloy.muzza.utils.makeTimeString
import com.maloy.muzza.viewmodels.AlbumViewModel
import com.maloy.muzza.ui.halo.haloToast
import com.maloy.muzza.ui.halo.HaloSpinner

@SuppressLint("UnusedBoxWithConstraintsScope")
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AlbumScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
    viewModel: AlbumViewModel = hiltViewModel(),
) {
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return

    val isPlaying by playerConnection.isPlaying.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()

    val albumWithSongs by viewModel.albumWithSongs.collectAsState()
    val otherVersions by viewModel.otherVersions.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    val songsLength = remember(albumWithSongs) {
        albumWithSongs?.songs?.fastSumBy { it.song.duration } ?: 0
    }

    val downloadUtil = LocalDownloadUtil.current
    var downloadState by remember {
        mutableIntStateOf(Download.STATE_STOPPED)
    }

    val state = rememberLazyListState()
    val lazyChecker by remember {
        derivedStateOf {
            state.firstVisibleItemIndex > 0
        }
    }

    val isRefreshing by viewModel.isRefreshing.collectAsState()
    val pullRefreshState = rememberPullToRefreshState()

    var inSelectMode by rememberSaveable { mutableStateOf(false) }
    val selection = rememberSaveable(
        saver = listSaver<MutableList<Int>, Int>(
            save = { it.toList() },
            restore = { it.toMutableStateList() }
        )
    ) { mutableStateListOf() }
    val onExitSelectionMode = {
        inSelectMode = false
        selection.clear()
    }
    if (inSelectMode) {
        BackHandler(onBack = onExitSelectionMode)
    }

    LaunchedEffect(albumWithSongs) {
        val songs = albumWithSongs?.songs?.map { it.id }
        if (songs.isNullOrEmpty()) return@LaunchedEffect
        downloadUtil.downloads.collect { downloads ->
            downloadState =
                if (songs.all { downloads[it]?.state == Download.STATE_COMPLETED })
                    Download.STATE_COMPLETED
                else if (songs.all {
                        downloads[it]?.state == Download.STATE_QUEUED
                                || downloads[it]?.state == Download.STATE_DOWNLOADING
                                || downloads[it]?.state == Download.STATE_COMPLETED
                    })
                    Download.STATE_DOWNLOADING
                else
                    Download.STATE_STOPPED
        }
    }

    var showRemoveDownloadDialog by remember {
        mutableStateOf(false)
    }
    if (showRemoveDownloadDialog) {
        DefaultDialog(
            onDismiss = { showRemoveDownloadDialog = false },
            icon = { Icon(Icons.Rounded.CloudOff,null) },
            content = {
                Text(
                    text = stringResource(R.string.remove_download_album_confirm, albumWithSongs?.album?.title ?: return@DefaultDialog),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(horizontal = 18.dp)
                )
            },
            buttons = {
                TextButton(
                    onClick = { showRemoveDownloadDialog = false }
                ) {
                    Text(text = stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = {
                        showRemoveDownloadDialog = false
                        albumWithSongs?.songs?.forEach { song ->
                            DownloadService.sendRemoveDownload(
                                context,
                                ExoDownloadService::class.java,
                                song.id,
                                false
                            )
                        }
                    }
                ) {
                    Text(text = stringResource(android.R.string.ok))
                }
            }
        )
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
        // Below the sharp header photo, the rest of the page carries a fully blurred, upside-down
        // copy of the same cover. It is always on, with a dark veil so the song rows stay easy
        // to read.
        val backdropAlbum = albumWithSongs?.takeIf { it.songs.isNotEmpty() }?.album
        if (backdropAlbum != null) {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(Modifier.height(470.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clipToBounds()
                ) {
                    AsyncImage(
                        model = backdropAlbum.thumbnailUrl?.resize(1080, 1080),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = 1.22f
                                scaleY = -1.22f
                            }
                            .blur(40.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to MaterialTheme.colorScheme.background,
                                    0.10f to MaterialTheme.colorScheme.background.copy(alpha = 0.62f),
                                    0.50f to MaterialTheme.colorScheme.background.copy(alpha = 0.46f),
                                    1f to MaterialTheme.colorScheme.background.copy(alpha = 0.34f)
                                )
                            )
                    )
                }
            }
        }
        LazyColumn(
            state = state,
            // The photo runs under the status bar, so only the bottom is padded.
            contentPadding = PaddingValues(
                bottom = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding()
            )
        ) {
            val albumWithSongs = albumWithSongs
            val isPlayingAlbum = mediaMetadata?.album?.id == albumWithSongs?.album?.id
            if (albumWithSongs != null && albumWithSongs.songs.isNotEmpty()) {
                item {
                    val album = albumWithSongs.album
                    val artists = albumWithSongs.artists
                    val isPlayingAlbum = mediaMetadata?.album?.id == album.id
                    val bookmarked = album.bookmarkedAt != null
                    val metaLine = listOfNotNull(
                        "Album",
                        album.year?.toString(),
                        pluralStringResource(
                            R.plurals.n_song,
                            albumWithSongs.songs.size,
                            albumWithSongs.songs.size
                        ),
                        makeTimeString(songsLength * 1000L)
                    ).joinToString("  ·  ")
                    val shareAlbum = {
                        val intent = Intent().apply {
                            action = Intent.ACTION_SEND
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "https://music.youtube.com/browse/${album.id}"
                            )
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    }
                    val openMenu = {
                        menuState.show {
                            AlbumMenu(
                                originalAlbum = Album(album, artists),
                                navController = navController,
                                onDismiss = menuState::dismiss
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        // The cover fills the top of the page, under the status bar, and fades
                        // into the page colour at its bottom edge.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(470.dp)
                        ) {
                            AsyncImage(
                                model = album.thumbnailUrl?.resize(1080, 1080),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Black.copy(alpha = 0.38f),
                                            0.30f to Color.Transparent,
                                            0.55f to Color.Transparent,
                                            0.80f to MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
                                            1f to MaterialTheme.colorScheme.background
                                        )
                                    )
                            )
                            if (!inSelectMode) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .windowInsetsPadding(WindowInsets.statusBars)
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    HaloRoundIcon(
                                        onClick = { navController.navigateUp() },
                                        icon = R.drawable.arrow_back
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        HaloRoundIcon(onClick = shareAlbum, icon = R.drawable.share)
                                        HaloRoundIcon(onClick = openMenu, icon = R.drawable.more_vert)
                                    }
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .padding(bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AutoResizeText(
                                    text = album.title,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSizeRange = FontSizeRange(24.sp, 32.sp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .combinedClickable(onClick = openMenu)
                                )
                                if (artists.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = buildAnnotatedString {
                                            withStyle(
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontWeight = FontWeight.Medium,
                                                    color = Color.White.copy(alpha = 0.92f)
                                                ).toSpanStyle()
                                            ) {
                                                artists.fastForEachIndexed { index, artist ->
                                                    val link = LinkAnnotation.Clickable(artist.id) {
                                                        navController.navigate("artist/${artist.id}")
                                                    }
                                                    withLink(link) {
                                                        append(artist.name)
                                                    }
                                                    if (index != artists.lastIndex) {
                                                        append(", ")
                                                    }
                                                }
                                            }
                                        },
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.75f),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Shuffle, the big Play pill and add to queue, right under the photo.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            HaloRoundIcon(
                                onClick = {
                                    playerConnection.playQueue(
                                        ListQueue(
                                            title = album.title,
                                            items = albumWithSongs.songs.shuffled().map { it.toMediaItem(context) }
                                        )
                                    )
                                },
                                icon = R.drawable.shuffle,
                                big = true,
                                background = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(26.dp))
                                    .background(Color.White)
                                    .clickable {
                                        if (isPlayingAlbum) {
                                            playerConnection.togglePlayPause()
                                        } else {
                                            playerConnection.playQueue(
                                                ListQueue(
                                                    title = album.title,
                                                    items = albumWithSongs.songs.map { it.toMediaItem(context) }
                                                )
                                            )
                                        }
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(if (isPlayingAlbum && isPlaying) R.drawable.pause else R.drawable.play),
                                    contentDescription = null,
                                    tint = Color(0xFF101012),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(if (isPlayingAlbum && isPlaying) R.string.pause else R.string.play),
                                    color = Color(0xFF101012),
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp
                                )
                            }
                            HaloRoundIcon(
                                onClick = {
                                    playerConnection.addToQueue(
                                        items = albumWithSongs.songs.map { it.toMediaItem() }
                                    )
                                },
                                icon = R.drawable.add,
                                big = true,
                                background = MaterialTheme.colorScheme.surfaceContainerHigh
                            )
                        }

                        // Favourites and download stay one tap away, in a quiet row.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 2.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HaloAlbumAction(
                                icon = if (bookmarked) R.drawable.favorite else R.drawable.favorite_border,
                                label = if (bookmarked) "In favourites" else "Favourites",
                                onClick = {
                                    database.query {
                                        update(album.toggleLike())
                                        update(album.localToggleLike())
                                    }
                                }
                            )
                            when (downloadState) {
                                Download.STATE_COMPLETED -> HaloAlbumAction(
                                    icon = R.drawable.offline,
                                    label = "Downloaded",
                                    onClick = { showRemoveDownloadDialog = true }
                                )
                                Download.STATE_DOWNLOADING -> HaloAlbumAction(
                                    icon = R.drawable.download,
                                    label = "Downloading",
                                    onClick = {
                                        albumWithSongs.songs.forEach { song ->
                                            DownloadService.sendRemoveDownload(
                                                context,
                                                ExoDownloadService::class.java,
                                                song.id,
                                                false
                                            )
                                        }
                                    }
                                )
                                else -> HaloAlbumAction(
                                    icon = R.drawable.download,
                                    label = "Download",
                                    onClick = {
                                        if (isInternetAvailable(context)) {
                                            albumWithSongs.songs.forEach { song ->
                                                val downloadRequest =
                                                    DownloadRequest.Builder(
                                                        song.id,
                                                        song.id.toUri()
                                                    )
                                                        .setCustomCacheKey(song.id)
                                                        .setData(song.song.title.toByteArray())
                                                        .build()
                                                DownloadService.sendAddDownload(
                                                    context,
                                                    ExoDownloadService::class.java,
                                                    downloadRequest,
                                                    false
                                                )
                                            }
                                        } else {
                                            context.haloToast(R.string.download_warning, long = true)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                itemsIndexed(
                    items = albumWithSongs.songs,
                    key = { _, song -> song.id }
                ) { index, song ->
                    val onCheckedChange: (Boolean) -> Unit = {
                        if (it) {
                            selection.add(index)
                        } else {
                            selection.remove(index)
                        }
                    }
                    if (index == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.n_song,
                                    albumWithSongs.songs.size,
                                    albumWithSongs.songs.size
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal
                            )
                        }
                    }
                    SongListItem(
                        song = song,
                        albumIndex = index + 1,
                        isActive = song.id == mediaMetadata?.id,
                        isPlaying = isPlaying,
                        showInLibraryIcon = true,
                        isSwipeable = !inSelectMode,
                        trailingContent = {
                            if (inSelectMode) {
                                Checkbox(
                                    checked = index in selection,
                                    onCheckedChange = onCheckedChange
                                )
                            } else {
                                IconButton(
                                    onClick = {
                                        menuState.show {
                                            SongMenu(
                                                originalSong = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss
                                            )
                                        }
                                    }
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.more_vert),
                                        contentDescription = null
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    if (inSelectMode) {
                                        onCheckedChange(index !in selection)
                                    } else if (song.id == mediaMetadata?.id) {
                                        playerConnection.player.togglePlayPause()
                                    } else {
                                        playerConnection.playQueue(
                                            ListQueue(
                                                title = albumWithSongs.album.title,
                                                items = albumWithSongs.songs.map { it.toMediaItem(context) },
                                                startIndex = index
                                            )
                                        )
                                    }
                                },
                                onLongClick = {
                                    if (!inSelectMode) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        inSelectMode = true
                                        onCheckedChange(true)
                                    }
                                }
                            )
                    )
                }

                if (otherVersions.isNotEmpty()) {
                    item {
                        NavigationTitle(
                            title = stringResource(R.string.other_versions),
                        )
                    }
                    item {
                        LazyRow {
                            items(
                                items = otherVersions,
                                key = { it.id },
                            ) { item ->
                                YouTubeGridItem(
                                    item = item,
                                    isActive = mediaMetadata?.album?.id == item.id,
                                    isPlaying = isPlaying,
                                    navController = navController,
                                    modifier =
                                        Modifier
                                            .combinedClickable(
                                                onClick = { navController.navigate("album/${item.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        YouTubeAlbumMenu(
                                                            albumItem = item,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            )
                                            .animateItem(),
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    ShimmerHost {
                        Column(Modifier.padding(12.dp)) {
                            PlaylistAlbumItemPlaceHolder()

                            Spacer(Modifier.padding(8.dp))

                            ButtonRowPlaceHolder(buttonCount = 4)

                            Spacer(Modifier.padding(8.dp))

                            ButtonRowPlaceHolder(buttonCount = 2)

                            Spacer(Modifier.padding(8.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextPlaceholder(
                                    modifier = Modifier
                                        .fillMaxWidth(0.4f)
                                        .height(20.dp)
                                )
                            }
                        }
                        repeat(6) {
                            ListItemPlaceHolder()
                        }
                    }
                }
            }
        }
        if (albumWithSongs?.songs != null && isInternetAvailable(context)) {
            Indicator(
                isRefreshing = isRefreshing,
                state = pullRefreshState,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(LocalPlayerAwareWindowInsets.current.asPaddingValues()),
            )
        }
        LazyColumnScrollbar(
            visible = lazyChecker,
            state = state
        )
        val isPlayingAlbum = mediaMetadata?.album?.id == albumWithSongs?.album?.id
        HideOnScrollFAB(
            visible = lazyChecker && !inSelectMode,
            lazyListState = state,
            icon = if (isPlayingAlbum && isPlaying) R.drawable.pause else R.drawable.play,
            onClick = {
                if (isPlayingAlbum) {
                    playerConnection.togglePlayPause()
                } else  {
                    playerConnection.playQueue(
                        ListQueue(
                            title = albumWithSongs?.album?.title,
                            items = albumWithSongs?.songs?.map { it.toMediaItem() }
                                ?: return@HideOnScrollFAB
                        )
                    )
                }
            }
        )
    }
    HaloTopAppBar(
        // At the top of the page the photo is the header: keep the bar clear so the cover
        // fills the screen up to the status bar. It turns solid only after the list scrolls.
        colors = if (!lazyChecker && !inSelectMode) {
            TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = Color.Transparent,
                scrolledContainerColor = Color.Transparent,
                titleContentColor = Color.White,
                navigationIconContentColor = Color.White,
                actionIconContentColor = Color.White,
            )
        } else {
            TopAppBarDefaults.centerAlignedTopAppBarColors()
        },
        title = {
            if (inSelectMode) {
                Text(pluralStringResource(R.plurals.n_selected, selection.size, selection.size))
            } else if (lazyChecker) {
                Text(albumWithSongs?.album?.title.orEmpty())
            }
        },
        navigationIcon = {
            if (inSelectMode) {
                IconButton(onClick = onExitSelectionMode) {
                    Icon(
                        painter = painterResource(R.drawable.close),
                        contentDescription = null,
                    )
                }
            } else if (lazyChecker) {
                IconButton(
                    onClick = navController::navigateUp,
                    onLongClick = navController::backToMain
                ) {
                    Icon(
                        painterResource(R.drawable.arrow_back),
                        contentDescription = null
                    )
                }
            }
        },
        actions = {
            if (inSelectMode) {
                Checkbox(
                    checked = selection.size == albumWithSongs?.songs?.size,
                    onCheckedChange = {
                        albumWithSongs?.let { albumWithSongs ->
                            if (selection.size == albumWithSongs.songs.size) {
                                selection.clear()
                            } else {
                                selection.clear()
                                selection.addAll(albumWithSongs.songs.indices)
                            }
                        }
                    }
                )
                IconButton(
                    enabled = selection.isNotEmpty(),
                    onClick = {
                        menuState.show {
                            SongSelectionMenu(
                                navController = navController,
                                selection = selection.mapNotNull { index ->
                                    albumWithSongs?.songs?.getOrNull(index)
                                },
                                onDismiss = menuState::dismiss,
                                onExitSelectionMode = onExitSelectionMode
                            )
                        }
                    }
                ) {
                    Icon(
                        painterResource(R.drawable.more_vert),
                        contentDescription = null
                    )
                }
            }
            if (!inSelectMode && lazyChecker && albumWithSongs != null && albumWithSongs?.songs?.isEmpty() != true) {
                IconButton(
                    onClick = {
                        menuState.show {
                            AlbumMenu(
                                originalAlbum = Album(
                                    albumWithSongs?.album ?: return@show,
                                    albumWithSongs?.artists ?: return@show
                                ),
                                navController = navController,
                                onDismiss = menuState::dismiss
                            )
                        }
                    }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.more_vert),
                        contentDescription = null
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior
    )
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
                .align(Alignment.BottomCenter)
        )
    }
}


/** A round glass button for the album page. Used on the photo and under it. */
@Composable
private fun HaloRoundIcon(
    onClick: () -> Unit,
    icon: Int,
    big: Boolean = false,
    background: Color = Color.Black.copy(alpha = 0.32f),
) {
    val size = if (big) 52.dp else 42.dp
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(if (big) 24.dp else 21.dp)
        )
    }
}

/** A quiet icon and label under the album actions. */
@Composable
private fun HaloAlbumAction(
    icon: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
