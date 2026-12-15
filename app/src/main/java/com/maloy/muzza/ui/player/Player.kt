@file:Suppress("NAME_SHADOWING")

package com.maloy.muzza.ui.player

import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.ui.halo.HaloGlassSpec
import com.maloy.muzza.ui.halo.LocalHaloStyle
import com.maloy.muzza.ui.halo.haloGlass

import android.content.Intent
import android.content.res.Configuration
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.media3.common.C
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.navigation.NavController
import coil.ImageLoader
import coil.imageLoader
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlin.math.abs
import com.maloy.muzza.LocalDatabase
import com.maloy.muzza.LocalListenTogetherManager
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.constants.DarkMode
import com.maloy.muzza.constants.DarkModeKey
import com.maloy.muzza.constants.ListItemHeight
import com.maloy.muzza.constants.NowPlayingEnableKey
import com.maloy.muzza.constants.NowPlayingPaddingKey
import com.maloy.muzza.constants.PlayerBackgroundStyle
import com.maloy.muzza.constants.PlayerBackgroundStyleKey
import com.maloy.muzza.constants.PlayerHorizontalPadding
import com.maloy.muzza.constants.PureBlackKey
import com.maloy.muzza.constants.QueuePeekHeight
import com.maloy.muzza.constants.ShowLyricsKey
import com.maloy.muzza.constants.SliderStyle
import com.maloy.muzza.constants.SliderStyleKey
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.constants.SongSortType
import com.maloy.muzza.constants.SongDurationTimeSkip
import com.maloy.muzza.constants.SongDurationTimeSkipKey
import com.maloy.muzza.constants.fullScreenLyricsKey
import com.maloy.muzza.db.MusicDatabase
import com.maloy.muzza.db.entities.Song
import com.maloy.muzza.extensions.toMediaItem
import com.maloy.muzza.extensions.toMediaItemWithPlaylist
import com.maloy.muzza.extensions.togglePlayPause
import com.maloy.muzza.playback.queues.ListQueue
import com.maloy.muzza.extensions.toggleRepeatMode
import com.maloy.muzza.extensions.toggleShuffleMode
import com.maloy.muzza.constants.HaloGesturesKey
import com.maloy.muzza.constants.HaloBackdropPresetKey
import com.maloy.muzza.constants.HaloCoverBlurKey
import com.maloy.muzza.constants.HaloPlayerBackdrop
import com.maloy.muzza.constants.HaloPlayerBackdropKey
import com.maloy.muzza.constants.HaloTapLyricsSeekKey
import com.maloy.muzza.constants.PlayerHeroEnabledKey
import com.maloy.muzza.constants.HeroImageAnchorKey
import com.maloy.muzza.constants.HeroImageAnchorXKey
import com.maloy.muzza.constants.HeroImageBrightnessKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.constants.HeroImageZoomKey
import com.maloy.muzza.constants.PlayerHeroBlurKey
import com.maloy.muzza.listentogether.RoomRole
import com.maloy.muzza.models.MediaMetadata
import com.maloy.muzza.ui.halo.HaloWallpaper
import com.maloy.muzza.ui.halo.LocalManiacMode
import com.maloy.muzza.ui.halo.LocalSpatialPlayer
import com.maloy.muzza.ui.halo.BackTapQuickPlay
import com.maloy.muzza.ui.halo.BackTapQuickPlayEffect
import com.maloy.muzza.ui.halo.BackTapSensitivity
import com.maloy.muzza.ui.halo.BackTapWhilePlaying
import com.maloy.muzza.ui.halo.ManiacAurora
import com.maloy.muzza.ui.halo.ManiacBurstPopup
import com.maloy.muzza.ui.halo.ManiacBurstState
import com.maloy.muzza.ui.halo.maniacGlowBorder
import com.maloy.muzza.ui.halo.maniacPress
import com.maloy.muzza.ui.halo.HaloBackdropPreset
import com.maloy.muzza.ui.halo.HaloPresetBackdrop
import com.maloy.muzza.ui.halo.maniacSpatialBackdrop
import com.maloy.muzza.ui.halo.maniacSpatialFloat
import com.maloy.muzza.ui.halo.rememberHaloForeground
import com.maloy.muzza.ui.halo.rememberManiacTilt
import com.maloy.muzza.ui.component.AsyncThumbnail
import com.maloy.muzza.ui.component.BottomSheet
import com.maloy.muzza.ui.component.Lyrics
import com.maloy.muzza.ui.component.BottomSheetState
import com.maloy.muzza.ui.component.ListDialog
import com.maloy.muzza.ui.menu.AddToPlaylistDialog
import com.maloy.innertube.YouTube
import com.maloy.muzza.ui.component.LocalMenuState
import com.maloy.muzza.ui.component.PlayerSliderTrack
import com.maloy.muzza.ui.halo.HaloProgressSlider
import com.maloy.muzza.ui.halo.HaloTransportButton
import com.maloy.muzza.ui.component.ResizableIconButton
import com.maloy.muzza.ui.component.ResizableImageButton
import com.maloy.muzza.ui.component.rememberBottomSheetState
import com.maloy.muzza.ui.menu.LyricsMenu
import com.maloy.muzza.ui.menu.PlayerMenu
import com.maloy.muzza.ui.theme.extractGradientColors
import com.maloy.muzza.utils.makeTimeString
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import me.saket.squiggles.SquigglySlider
import com.maloy.muzza.ui.halo.haloToast

/** No seek is waiting when the holder holds this value. */
private const val NO_SEEK = -1L

/**
 * Progress and times only.
 *
 * Everything it needs arrives as a lambda or a value that rarely changes, so a playback tick
 * invalidates this subtree alone. Keeping the clock out of [BottomSheetPlayer] is what lets the
 * rest of the sheet be skipped instead of re-composed on every tick.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerProgressBar(
    position: () -> Long,
    duration: () -> Long,
    sliderStyle: SliderStyle,
    sliderPosition: Long?,
    isPlaying: Boolean,
    onSliderPositionChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onBackgroundColor: Color,
) {
    val total = duration().let { if (it == C.TIME_UNSET || it < 0L) 0L else it }
    val current = (sliderPosition ?: position()).coerceIn(0L, total)
    val range = 0f..total.toFloat().coerceAtLeast(1f)

    Spacer(Modifier.height(8.dp))

    when (sliderStyle) {
        SliderStyle.DEFAULT -> {
            HaloProgressSlider(
                value = current.toFloat(),
                valueRange = range,
                onValueChange = { onSliderPositionChange(it.toLong()) },
                onValueChangeFinished = onSeekFinished,
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding)
            )
        }

        SliderStyle.SQUIGGLY -> {
            SquigglySlider(
                value = current.toFloat(),
                valueRange = range,
                onValueChange = { onSliderPositionChange(it.toLong()) },
                onValueChangeFinished = onSeekFinished,
                squigglesSpec = SquigglySlider.SquigglesSpec(
                    amplitude = if (isPlaying) 2.dp else 0.dp,
                    strokeWidth = 4.dp,
                ),
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding),
            )
        }

        SliderStyle.COMPOSE -> {
            Slider(
                value = current.toFloat(),
                valueRange = range,
                onValueChange = { onSliderPositionChange(it.toLong()) },
                onValueChangeFinished = onSeekFinished,
                thumb = { Spacer(modifier = Modifier.size(0.dp)) },
                track = { sliderState ->
                    PlayerSliderTrack(
                        sliderState = sliderState,
                        colors = SliderDefaults.colors()
                    )
                },
                modifier = Modifier.padding(horizontal = PlayerHorizontalPadding)
            )
        }
    }
    Spacer(Modifier.height(4.dp))

    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = PlayerHorizontalPadding + 4.dp)
    ) {
        Text(
            text = makeTimeString(current),
            style = MaterialTheme.typography.labelMedium,
            color = onBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Text(
            text = if (total > 0L) makeTimeString(total) else "",
            style = MaterialTheme.typography.labelMedium,
            color = onBackgroundColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Resolves the Back-Tap Quick Play choice to songs. "@liked" and "@local" are the built-in smart
 * mixes; every other value is "pl:<playlistId>".
 */
private suspend fun backTapSongs(database: MusicDatabase, selection: String): List<Song> =
    withContext(Dispatchers.IO) {
        when {
            selection == BackTapQuickPlay.LikedMix ->
                database.likedSongs(SongSortType.CREATE_DATE, false).first()

            selection == BackTapQuickPlay.LocalMix ->
                database.localSongs(SongSortType.CREATE_DATE, false).first()

            selection.startsWith(BackTapQuickPlay.PlaylistPrefix) ->
                database.playlistSongs(selection.removePrefix(BackTapQuickPlay.PlaylistPrefix))
                    .first()
                    .map { it.song }

            else -> emptyList()
        }
    }

/**
 * The queue id a Back-Tap choice maps to. Tagging the quick-play queue with it lets the next tap
 * recognise that this playlist is already loaded instead of starting it over.
 */
private fun backTapPlaylistId(selection: String): String? = when {
    selection == BackTapQuickPlay.LikedMix -> "LM"
    selection == BackTapQuickPlay.LocalMix -> "local"
    selection.startsWith(BackTapQuickPlay.PlaylistPrefix) ->
        selection.removePrefix(BackTapQuickPlay.PlaylistPrefix)

    else -> null
}

private suspend fun backTapTitle(database: MusicDatabase, selection: String): String =
    withContext(Dispatchers.IO) {
        when {
            selection == BackTapQuickPlay.LikedMix -> "Liked songs"
            selection == BackTapQuickPlay.LocalMix -> "On this device"
            selection.startsWith(BackTapQuickPlay.PlaylistPrefix) ->
                database.playlist(selection.removePrefix(BackTapQuickPlay.PlaylistPrefix))
                    .first()
                    ?.playlist
                    ?.name
                    ?: "your playlist"

            else -> "your playlist"
        }
    }

/** A quick-play playlist resolved and ready to start, or waiting for the listener's yes. */
private data class BackTapRequest(
    val title: String,
    val playlistId: String?,
    val songs: List<Song>,
)

private fun BackTapRequest.toQueue(context: android.content.Context) = ListQueue(
    title = title,
    items = songs.map { song ->
        if (playlistId != null) song.toMediaItemWithPlaylist(playlistId, context)
        else song.toMediaItem(context)
    },
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val lyricsEntity by playerConnection.currentLyrics.collectAsState(initial = null)
    val menuState = LocalMenuState.current
    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val pureBlack by rememberPreference(PureBlackKey, defaultValue = false)
    val haptic = LocalHapticFeedback.current
    val useBlackBackground = remember(isSystemInDarkTheme, darkTheme, pureBlack) {
        val useDarkTheme =
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        useDarkTheme && pureBlack
    }

    var showLyrics by rememberPreference(ShowLyricsKey, defaultValue = false)

    var fullScreenLyrics by rememberPreference(fullScreenLyricsKey, defaultValue = true)

    val sliderStyle by rememberEnumPreference(SliderStyleKey, SliderStyle.DEFAULT)

    val playbackState by playerConnection.playbackState.collectAsState()
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val repeatMode by playerConnection.repeatMode.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val playlistId = mediaMetadata?.playlist?.id
    val dbPlaylist = if (playlistId != null) {
        database.playlist(playlistId = playlistId).collectAsState(initial = null)
    } else {
        remember { mutableStateOf(null) }
    }
    val dbPlaylistValue by dbPlaylist
    val queueTitle by playerConnection.queueTitle.collectAsState()
    val queueTitleParams =
        if (queueTitle?.endsWith("\"") == true) queueTitle else "\"${queueTitle}\""
    val queueTitleText =
        if (queueTitle.isNullOrEmpty()) stringResource(R.string.your_queue_title) else queueTitleParams
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val firstArtistThumbnail = mediaMetadata?.artists?.first()?.thumbnailUrl
    val currentSongThumbnail = mediaMetadata?.thumbnailUrl

    val topSize = 50

    val context = LocalContext.current
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val isMuted by playerConnection.isMuted.collectAsState()
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState =
        listenTogetherManager?.role?.collectAsState(initial = RoomRole.GUEST)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val playerBackground by rememberEnumPreference(
        key = PlayerBackgroundStyleKey,
        defaultValue = PlayerBackgroundStyle.DEFAULT
    )

    // HALO player surface. The wallpaper is independent from album artwork: a song change never
    // replaces the user's background, and the background never changes what is playing.
    val (haloHeroVersion) = rememberPreference(HeroImageVersionKey, 0L)
    val (haloAnchor) = rememberPreference(HeroImageAnchorKey, 0.5f)
    val (haloAnchorX) = rememberPreference(HeroImageAnchorXKey, 0.5f)
    val (haloZoom) = rememberPreference(HeroImageZoomKey, 1f)
    val (haloWallpaperDarkness) = rememberPreference(HeroImageBrightnessKey, 0.28f)
    val (haloPlayerBlur) = rememberPreference(PlayerHeroBlurKey, 16)
    // Blur is the most expensive effect on a budget device and it softens the photo the user just
    // picked, so it is opt-in rather than on out of the box.
    val (haloPlayerBlurEnabled) = rememberPreference(PlayerHeroEnabledKey, false)
    val (haloBackdrop) = rememberEnumPreference(
        key = HaloPlayerBackdropKey,
        defaultValue = HaloPlayerBackdrop.COVER
    )
    // One choice only: the blur below the music controls is on or off. Any saved value above
    // zero counts as on, so an older install keeps its blur.
    val (haloCoverBlur) = rememberPreference(HaloCoverBlurKey, 18f)
    val haloCoverBlurOn = haloCoverBlur > 0f
    val coverBackdrop = haloBackdrop == HaloPlayerBackdrop.COVER
    // Cover mode: the song and artist text follows the cover swipe in real time. [coverSwipe]
    // is the live normalised offset reported by the cover (drag and settle), [coverSwipeDir]
    // only changes when the drag crosses zero, so the text panel does not recompose per pixel.
    val coverSwipe = remember { mutableFloatStateOf(0f) }
    val coverSwipeDir by remember {
        derivedStateOf {
            when {
                coverSwipe.floatValue < -0.001f -> -1
                coverSwipe.floatValue > 0.001f -> 1
                else -> 0
            }
        }
    }
    // When the track changes (swipe commit, next button or auto play) the old text slides out
    // and the new text slides in with the same offset curve as the cover.
    val titleSwipe = remember { Animatable(0f) }
    var titleSwipeAnchor by remember { mutableStateOf(mediaMetadata) }
    var titleSwipeIncoming by remember { mutableStateOf<MediaMetadata?>(null) }
    var titleSwipeDir by remember { mutableIntStateOf(1) }
    var titleSwipeAnimating by remember { mutableStateOf(false) }
    var lastTitleIndex by remember { mutableIntStateOf(playerConnection.player.currentMediaItemIndex) }
    LaunchedEffect(mediaMetadata?.id) {
        val mm = mediaMetadata
        if (mm == null) return@LaunchedEffect
        val anchor = titleSwipeAnchor
        if (anchor == null || anchor.id == mm.id) {
            titleSwipeAnchor = mm
            lastTitleIndex = playerConnection.player.currentMediaItemIndex
            return@LaunchedEffect
        }
        val index = playerConnection.player.currentMediaItemIndex
        val swipe = coverSwipe.floatValue
        val dir = when {
            abs(swipe) > 0.01f -> if (swipe < 0f) -1 else 1
            index != lastTitleIndex -> if (index > lastTitleIndex) -1 else 1
            else -> 1
        }
        titleSwipeDir = dir
        titleSwipeIncoming = mm
        titleSwipeAnimating = true
        val start = if (abs(swipe) > 0.01f) swipe.coerceIn(-1f, 1f) else 0f
        titleSwipe.snapTo(start)
        titleSwipe.animateTo(dir.toFloat(), tween(220))
        titleSwipeAnchor = mm
        titleSwipeIncoming = null
        titleSwipe.snapTo(0f)
        titleSwipeAnimating = false
        lastTitleIndex = index
    }
    val haloWallpaper = haloBackdrop == HaloPlayerBackdrop.HERO && haloHeroVersion > 0L
    // The four built-in lights. They only paint when this surface has no photo: a wallpaper, or
    // the blurred artwork, still wins.
    val (haloBackdropPresetId) = rememberPreference(HaloBackdropPresetKey, "")
    val haloBackdropPreset = remember(haloBackdropPresetId) {
        HaloBackdropPreset.fromId(haloBackdropPresetId)
    }
    val (haloGestures) = rememberPreference(HaloGesturesKey, true)
    val (haloTapLyricsSeek) = rememberPreference(HaloTapLyricsSeekKey, true)

    // 3D Spatial Player: one tilt for the whole player. The backdrop, the controls and the hero
    // all read this, so the three layers move as one object. Only one sensor is ever registered;
    // it lives inside rememberManiacTilt and is released when the player leaves composition.
    val spatial = LocalSpatialPlayer.current
    val motion = LocalManiacMode.current || spatial
    // Only while the sheet is open: a collapsed mini player registers no sensor at all, and
    // expanding captures a fresh level reference.
    val playerTilt = rememberManiacTilt(motion && !state.isCollapsed)

    val useDarkTheme = remember(darkTheme, isSystemInDarkTheme) {
        if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
    }

    val onBackgroundColor = if (haloWallpaper || haloBackdrop == HaloPlayerBackdrop.COVER) {
        Color.White
    } else when (playerBackground) {
        PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.secondary
        else ->
            if (useDarkTheme)
                MaterialTheme.colorScheme.onSurface
            else
                if (pureBlack && darkTheme == DarkMode.ON && isSystemInDarkTheme)
                    Color.White
                else
                    MaterialTheme.colorScheme.onPrimary
    }

    // HALO's transport is monochrome by default: white on dark surfaces, black on light ones.
    // The accent lives in the artwork and the wallpaper, never on play/pause.
    val haloInk = if (haloWallpaper || useDarkTheme) Color.White else Color.Black
    val haloInkInverse = if (haloWallpaper || useDarkTheme) Color.Black else Color.White

    // Immersive stage: the cover steps aside so the background carries the player, with or
    // without lyrics open. It starts on when the player already sits on a wallpaper.
    var immersiveStage by rememberSaveable { mutableStateOf(haloWallpaper) }
    val coverSteppedAside = showLyrics || haloWallpaper || immersiveStage

    val (nowPlayingEnable) = rememberPreference(NowPlayingEnableKey, defaultValue = true)
    val (nowPlayingPadding) = rememberPreference(NowPlayingPaddingKey, defaultValue = 35)

    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }

    LaunchedEffect(mediaMetadata, playerBackground) {
        if (useBlackBackground && playerBackground != PlayerBackgroundStyle.BLUR) {
            gradientColors = listOf(Color.Black, Color.Black)
        }
        if (useBlackBackground && playerBackground != PlayerBackgroundStyle.GRADIENT) {
            gradientColors = listOf(Color.Black, Color.Black)
        } else if (playerBackground == PlayerBackgroundStyle.GRADIENT) {
            withContext(Dispatchers.IO) {
                // The app's shared loader, not a brand-new one: building an ImageLoader per
                // track threw away the memory and disk caches, so the next covers were decoded
                // from scratch and the player stuttered every time the song changed.
                val result = (context.imageLoader.execute(
                    ImageRequest.Builder(context).data(mediaMetadata?.thumbnailUrl)
                        .allowHardware(false).build(),
                ).drawable as? BitmapDrawable)?.bitmap?.extractGradientColors()

                result?.let {
                    gradientColors = it
                }
            }
        } else {
            gradientColors = emptyList()
        }
    }

    var position by remember(playbackState) {
        mutableLongStateOf(playerConnection.player.currentPosition)
    }
    var duration by remember(playbackState) {
        mutableLongStateOf(playerConnection.player.duration)
    }
    val (songDurationTimeSkip) = rememberEnumPreference(
        SongDurationTimeSkipKey,
        defaultValue = SongDurationTimeSkip.FIVE
    )
    var sliderPosition by remember {
        mutableStateOf<Long?>(null)
    }
    // A tap on the timeline sets the value and finishes in the same frame, before anything can
    // recompose. The slider's own release callback therefore cannot read [sliderPosition]: it was
    // still null when the slider was built, so the seek never ran and the bar stayed stuck at the
    // tapped time. The target is kept in a plain holder, written the moment the finger moves, so
    // a tap and a drag both seek.
    val seekTarget = remember { LongArray(1) { NO_SEEK } }

    // A finger on the timeline levels the midground: the controls stop leaning while the seek bar
    // is dragged, then spring back to the phone's own tilt as soon as the drag ends.
    LaunchedEffect(sliderPosition) {
        if (sliderPosition != null) playerTilt.beginSeek() else playerTilt.endSeek()
    }

    // Back-Tap Quick Play. The detector registers on ON_RESUME and releases on ON_PAUSE, so the
    // accelerometer is alive only while this player is actually on screen.
    val (backTapEnabled) = rememberPreference(HaloExtra.BackTapQuickPlayKey, false)
    val (backTapSelection) = rememberPreference(HaloExtra.BackTapPlaylistKey, "")
    val (backTapSensitivity) = rememberEnumPreference(
        HaloExtra.BackTapSensitivityKey,
        BackTapSensitivity.MEDIUM,
    )
    val (backTapWhilePlaying) = rememberEnumPreference(
        HaloExtra.BackTapWhilePlayingKey,
        BackTapWhilePlaying.PAUSED,
    )
    val backTapScope = rememberCoroutineScope()
    // Set only when the listener has to confirm: the tap is held, the playing song is untouched.
    var backTapAsk by remember { mutableStateOf<BackTapRequest?>(null) }
    BackTapQuickPlayEffect(
        enabled = backTapEnabled && !isListenTogetherGuest,
        sensitivity = backTapSensitivity,
        onDoubleTap = {
            val selection = backTapSelection
            if (selection.isNotEmpty()) {
                backTapScope.launch {
                    val songs = backTapSongs(database, selection)
                    if (songs.isEmpty()) return@launch
                    val title = backTapTitle(database, selection)
                    val playlistId = backTapPlaylistId(selection)
                    // Closing the player clears its items but leaves the old queue title behind, so
                    // the title alone would still claim this playlist is loaded. It only counts as
                    // already playing when the queue is really there and not stopped or finished.
                    val player = playerConnection.player
                    val queueStillLoaded =
                        player.mediaItemCount > 0 &&
                            player.currentMediaItem != null &&
                            player.playbackState != androidx.media3.common.Player.STATE_IDLE &&
                            player.playbackState != androidx.media3.common.Player.STATE_ENDED
                    val currentPlaylistId = playerConnection.mediaMetadata.value?.playlist?.id
                    val alreadyLoaded = queueStillLoaded && (
                        (playlistId != null && playlistId == currentPlaylistId) ||
                            (title.isNotBlank() && playerConnection.queueTitle.value == title)
                        )
                    if (alreadyLoaded) {
                        // This playlist is already the queue: never restart it from the top, just
                        // pick playback back up if it was paused.
                        if (!playerConnection.player.isPlaying) playerConnection.play()
                        context.haloToast("Already playing $title")
                        return@launch
                    }
                    val request = BackTapRequest(title = title, playlistId = playlistId, songs = songs)
                    // A tap is a guess, and cutting a song that is already playing is the worst
                    // thing a guess can do here: mid-playback the listener decides how much the
                    // gesture is trusted instead of losing the song they were listening to.
                    if (player.isPlaying) {
                        when (backTapWhilePlaying) {
                            BackTapWhilePlaying.PAUSED -> {
                                context.haloToast("Back tap is paused while music plays")
                                return@launch
                            }

                            BackTapWhilePlaying.ASK -> {
                                backTapAsk = request
                                return@launch
                            }

                            BackTapWhilePlaying.ALWAYS -> Unit
                        }
                    }
                    playerConnection.playQueue(request.toQueue(context))
                    context.haloToast("Playing $title")
                }
            }
        },
    )

    backTapAsk?.let { request ->
        AlertDialog(
            onDismissRequest = { backTapAsk = null },
            title = { Text("Start ${request.title}?") },
            text = {
                Text(
                    "A song is already playing. A back tap starts your quick-play playlist " +
                        "from its first song and replaces it."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        backTapAsk = null
                        playerConnection.playQueue(request.toQueue(context))
                    },
                ) { Text("Play it") }
            },
            dismissButton = {
                TextButton(onClick = { backTapAsk = null }) { Text("Keep playing") }
            },
        )
    }
    // Maniac mode: like, shuffle and play throw a short burst, and the two mode controls carry
    // a slowly turning rim. Nothing is drawn at all unless the mode is on.
    val maniacBurst = remember { ManiacBurstState() }
    ManiacBurstPopup(state = maniacBurst, color = haloInk)

    var showDetailsDialog by remember { mutableStateOf(false) }
    if (showDetailsDialog) {
        DetailsDialog(
            onDismiss = { showDetailsDialog = false }
        )
    }

    var showGoToAlbumPlaylistDialog by remember { mutableStateOf(false) }
    if (showGoToAlbumPlaylistDialog) {
        ListDialog(
            onDismiss = { showGoToAlbumPlaylistDialog = false }
        ) {
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                        .padding(horizontal = 24.dp)
                        .clickable(onClick = {
                            navController.navigate("album/${mediaMetadata?.album?.id}")
                            state.collapseSoft()
                            showGoToAlbumPlaylistDialog = false
                        }),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.album),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.view_album),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            item {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(ListItemHeight)
                        .padding(horizontal = 24.dp)
                        .clickable(onClick = {
                            mediaMetadata.let { mediaMetadata ->
                                if (dbPlaylistValue?.playlist?.id != null) {
                                    navController.navigate("local_playlist/${mediaMetadata?.playlist?.id}")
                                } else when (mediaMetadata?.playlist?.id) {
                                    "LM" -> navController.navigate("auto_playlist/liked_songs")
                                    "libraryMusic" -> navController.navigate("AutoPlaylistLibrary")
                                    "downloaded" -> navController.navigate("auto_playlist/downloaded_songs")
                                    "top" -> navController.navigate("top_playlist/$topSize")
                                    "cached" -> navController.navigate("CachedPlaylist")
                                    "local" -> navController.navigate("AutoPlaylistLocal")
                                    else -> navController.navigate("online_playlist/${mediaMetadata?.playlist?.id}")
                                }
                            }
                            state.collapseSoft()
                            showGoToAlbumPlaylistDialog = false
                        }),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.playlist_play),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = stringResource(R.string.view_playlist),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(playbackState) {
        if (playbackState == STATE_READY) {
            while (isActive) {
                // A folded sheet only needs a readable progress bar; the open player needs a live
                // slider. Ticking at 10 Hz while collapsed recomposed the player - and the mini
                // player sitting over Home - a hundred times a second, which is exactly the
                // stutter that showed up while scrolling the feed or dragging the sheet.
                delay(if (state.isCollapsed) 500L else 150L)
                position = playerConnection.player.currentPosition
                duration = playerConnection.player.duration
            }
        }
    }

    LaunchedEffect(!showLyrics && !fullScreenLyrics) {
        fullScreenLyrics = true
    }

    LaunchedEffect(!showLyrics) {
        fullScreenLyrics = true
    }

    val queueSheetState = rememberBottomSheetState(
        dismissedBound = QueuePeekHeight + WindowInsets.systemBars.asPaddingValues()
            .calculateBottomPadding(),
        expandedBound = state.expandedBound,
    )

    BottomSheet(
        state = state,
        modifier = modifier,
        backgroundColor = when {
            // The wallpaper paints over this, but the sheet itself stays opaque: a blurred photo
            // fades at its edges and the home feed must never show through that fade.
            haloWallpaper -> Color.Black
            pureBlack && (darkTheme == DarkMode.ON || useBlackBackground) -> Color.Black
            useDarkTheme || playerBackground == PlayerBackgroundStyle.DEFAULT -> MaterialTheme.colorScheme.surfaceContainer
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        collapsedBackgroundColor = MaterialTheme.colorScheme.surfaceContainer,
        onDismiss = {
            playerConnection.player.stop()
            playerConnection.player.clearMediaItems()
        },
        collapsedContent = {
            MiniPlayer(
                position = { position },
                duration = { duration },
            )
        }
    ) {
        val controlsContent: @Composable ColumnScope.(MediaMetadata) -> Unit = { mediaMetadata ->
            Row(
                horizontalArrangement = Arrangement.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = PlayerHorizontalPadding)
            ) {
                if (!firstArtistThumbnail.isNullOrEmpty() && mediaMetadata.artists.size == 1 && !showLyrics) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = firstArtistThumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(enabled = mediaMetadata.artists.first().id != null && !mediaMetadata.isLocal) {
                                    navController.navigate("artist/${mediaMetadata.artists.first().id}")
                                    state.collapseSoft()
                                }
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                } else {
                    if (showLyrics) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            AsyncThumbnail(
                                thumbnailUrl = currentSongThumbnail,
                                isLocalImageThumbnail = mediaMetadata.isLocal,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(13.dp))
                                    .clickable(enabled = mediaMetadata.album != null) {
                                        navController.navigate("album/${mediaMetadata.album!!.id}")
                                        state.collapseSoft()
                                    }
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                ) {
                    val onTrackTitleClick: (MediaMetadata) -> Unit = { md ->
                        when {
                            md.album != null && md.playlist?.id != null -> {
                                showGoToAlbumPlaylistDialog = true
                            }
                            md.album != null && !md.isVideoSong -> {
                                navController.navigate("album/${md.album.id}")
                                state.collapseSoft()
                            }
                            md.playlist?.id != null -> {
                                if (dbPlaylistValue?.playlist?.id != null) {
                                    navController.navigate("local_playlist/${md.playlist.id}")
                                } else when (md.playlist.id) {
                                    "LM" -> navController.navigate("auto_playlist/liked_songs")
                                    "libraryMusic" -> navController.navigate("AutoPlaylistLibrary")
                                    "downloaded" -> navController.navigate("auto_playlist/downloaded_songs")
                                    "top" -> navController.navigate("top_playlist/$topSize")
                                    "cached" -> navController.navigate("CachedPlaylist")
                                    "local" -> navController.navigate("AutoPlaylistLocal")
                                    else -> navController.navigate("online_playlist/${md.playlist.id}")
                                }
                                state.collapseSoft()
                            }
                        }
                    }
                    val onTrackArtistClick: (MediaMetadata, String?) -> Unit = { md, artistId ->
                        if (artistId != null && !md.isLocal) {
                            navController.navigate("artist/$artistId")
                            state.collapseSoft()
                        }
                    }

                    if (coverBackdrop) {
                        val player = playerConnection.player
                        val anchorMeta = titleSwipeAnchor ?: mediaMetadata
                        val slideDir = if (titleSwipeAnimating) titleSwipeDir else coverSwipeDir
                        val incomingMeta: MediaMetadata? = if (titleSwipeAnimating) {
                            titleSwipeIncoming
                        } else if (slideDir != 0) {
                            val neighbourIndex =
                                if (slideDir < 0) player.nextMediaItemIndex else player.previousMediaItemIndex
                            if (neighbourIndex != -1) {
                                player.getMediaItemAt(neighbourIndex).localConfiguration?.tag as? MediaMetadata
                            } else null
                        } else null

                        TrackTextBlock(
                            metadata = anchorMeta,
                            titleColor = onBackgroundColor,
                            artistColor = onBackgroundColor.copy(alpha = 0.72f),
                            onTitleClick = onTrackTitleClick,
                            onArtistClick = onTrackArtistClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    val progress =
                                        if (titleSwipeAnimating) titleSwipe.value else coverSwipe.floatValue
                                    translationX = progress * size.width
                                }
                        )
                        if (incomingMeta != null) {
                            TrackTextBlock(
                                metadata = incomingMeta,
                                titleColor = onBackgroundColor,
                                artistColor = onBackgroundColor.copy(alpha = 0.72f),
                                onTitleClick = onTrackTitleClick,
                                onArtistClick = onTrackArtistClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val progress =
                                            if (titleSwipeAnimating) titleSwipe.value else coverSwipe.floatValue
                                        translationX = (progress - slideDir) * size.width
                                    }
                            )
                        }
                    } else {
                        AnimatedContent(
                            targetState = mediaMetadata.title,
                            transitionSpec = { fadeIn() togetherWith fadeOut() },
                            label = "",
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = (-0.15).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = onBackgroundColor,
                                modifier =
                                    Modifier
                                        .basicMarquee()
                                        .clickable(enabled = mediaMetadata.album != null && !mediaMetadata.isVideoSong || mediaMetadata.playlist?.id != null) {
                                            when {
                                                mediaMetadata.album != null && mediaMetadata.playlist?.id != null -> {
                                                    showGoToAlbumPlaylistDialog = true
                                                }

                                                mediaMetadata.album != null && !mediaMetadata.isVideoSong -> {
                                                    navController.navigate("album/${mediaMetadata.album.id}")
                                                    state.collapseSoft()
                                                }

                                                mediaMetadata.playlist?.id != null -> {
                                                    if (dbPlaylistValue?.playlist?.id != null) {
                                                        navController.navigate("local_playlist/${mediaMetadata.playlist.id}")
                                                    } else when (mediaMetadata.playlist.id) {
                                                        "LM" -> navController.navigate("auto_playlist/liked_songs")
                                                        "libraryMusic" -> navController.navigate("AutoPlaylistLibrary")
                                                        "downloaded" -> navController.navigate("auto_playlist/downloaded_songs")
                                                        "top" -> navController.navigate("top_playlist/$topSize")
                                                        "cached" -> navController.navigate("CachedPlaylist")
                                                        "local" -> navController.navigate("AutoPlaylistLocal")
                                                        else -> navController.navigate("online_playlist/${mediaMetadata.playlist.id}")
                                                    }
                                                    state.collapseSoft()
                                                }
                                            }
                                        }
                            )
                        }

                        Row(
                            modifier = Modifier.offset(y = 22.dp)
                        ) {
                            if (mediaMetadata.explicit) {
                                Icon(
                                    painter = painterResource(R.drawable.explicit),
                                    contentDescription = null,
                                    tint = onBackgroundColor,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .padding(end = 1.dp)
                                )
                            }
                            mediaMetadata.artists.fastForEachIndexed { index, artist ->
                                AnimatedContent(
                                    targetState = artist.name,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "",
                                ) { name ->
                                    Text(
                                        text = name.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        letterSpacing = 1.8.sp,
                                        color = onBackgroundColor.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        modifier =
                                            Modifier.clickable(enabled = artist.id != null && !mediaMetadata.isLocal) {
                                                navController.navigate("artist/${artist.id}")
                                                state.collapseSoft()
                                            },
                                    )
                                }

                                if (index != mediaMetadata.artists.lastIndex) {
                                    AnimatedContent(
                                        targetState = ", ",
                                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                                        label = "",
                                    ) { comma ->
                                        Text(
                                            text = comma,
                                            fontSize = 10.sp,
                                            letterSpacing = 1.8.sp,
                                            color = onBackgroundColor.copy(alpha = 0.72f),
                                        )
                                    }
                                }
                            }
                        }

                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (!showLyrics) {
                    Box(
                        modifier = Modifier
                            .offset(y = 5.dp)
                            .size(32.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (currentSong?.song?.liked == true) haloInk
                                else haloInk.copy(alpha = 0.14f)
                            )
                            .maniacGlowBorder(cornerRadius = 16.dp)
                    ) {
                        ResizableIconButton(
                            icon = if (currentSong?.song?.liked == true) R.drawable.favorite else R.drawable.favorite_border,
                            color = if (currentSong?.song?.liked == true) haloInkInverse else haloInk,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp),
                            onClick = {
                                maniacBurst.fire()
                                playerConnection.toggleLike()
                                currentSong?.song?.localToggleLike()
                            }
                        )
                    }

                    Spacer(modifier = Modifier.width(7.dp))

                    // Immersive stage works here too: the artwork steps to the side and the
                    // background takes the middle, without lyrics being open.
                    Box(
                        modifier = Modifier
                            .offset(y = 5.dp)
                            .size(32.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (coverSteppedAside) haloInk else haloInk.copy(alpha = 0.14f)
                            )
                    ) {
                        ResizableImageButton(
                            icon = Icons.Default.Fullscreen,
                            color = if (coverSteppedAside) haloInkInverse else haloInk,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp),
                            onClick = {
                                immersiveStage = !immersiveStage
                            }
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .offset(y = 5.dp)
                            .size(32.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(haloInk.copy(alpha = 0.14f))
                    ) {
                        ResizableImageButton(
                            icon = Icons.Default.Fullscreen,
                            color = haloInk,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(22.dp)
                                .combinedClickable(
                                    onClick = {
                                        fullScreenLyrics = !fullScreenLyrics
                                    },
                                    onLongClick = {
                                        fullScreenLyrics = !fullScreenLyrics
                                        showLyrics = !showLyrics
                                    }
                                )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(7.dp))

                Box(
                    modifier = Modifier
                        .offset(y = 5.dp)
                        .size(32.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(haloInk.copy(alpha = 0.14f))
                ) {
                    ResizableIconButton(
                        icon = R.drawable.more_vert,
                        color = haloInk,
                        modifier = Modifier.size(18.dp)
                            .align(Alignment.Center),
                        onClick = {
                            menuState.show {
                                if (!showLyrics) {
                                    PlayerMenu(
                                        mediaMetadata = mediaMetadata,
                                        navController = navController,
                                        bottomSheetState = state,
                                        onShowDetailsDialog = { showDetailsDialog = true },
                                        onDismiss = menuState::dismiss
                                    )
                                } else {
                                    LyricsMenu(
                                        lyricsProvider = { lyricsEntity },
                                        mediaMetadataProvider = { mediaMetadata },
                                        onDismiss = menuState::dismiss,
                                        navController = navController,
                                        state = state
                                    )
                                }
                            }
                        }
                    )
                }
            }

            // The seek bar lives in its own composable: it is the only part of the player that
            // has to change with the clock. Reading the position here re-composed the cover, the
            // titles, the transport and the whole lyrics column several times a second, which is
            // what made the sheet feel heavy while it was dragged and left open.
            PlayerProgressBar(
                position = { position },
                duration = { duration },
                sliderStyle = sliderStyle,
                sliderPosition = sliderPosition,
                isPlaying = isPlaying,
                onSliderPositionChange = { value ->
                    seekTarget[0] = value
                    sliderPosition = value
                },
                onSeekFinished = {
                    val target = seekTarget[0]
                    seekTarget[0] = NO_SEEK
                    if (target != NO_SEEK) {
                        val player = playerConnection.player
                        val end = player.duration.let { if (it > 0L) it else Long.MAX_VALUE }
                        val wanted = target.coerceIn(0L, end)
                        player.seekTo(wanted)
                        position = wanted
                    }
                    sliderPosition = null
                },
                onBackgroundColor = onBackgroundColor,
            )

            if (fullScreenLyrics) {
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = PlayerHorizontalPadding)
                ) {
                    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()

                    HaloTransportButton(
                        onClick = {
                            maniacBurst.fire()
                            playerConnection.player.toggleShuffleMode()
                        },
                        tint = haloInk,
                        active = shuffleModeEnabled,
                        enabled = !isListenTogetherGuest,
                        modifier = Modifier
                            .maniacPress()
                            .maniacGlowBorder(cornerRadius = 19.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = stringResource(R.string.shuffle),
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    HaloTransportButton(
                        onClick = {},
                        tint = haloInk,
                        enabled = canSkipPrevious && !isListenTogetherGuest,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_previous),
                            contentDescription = null,
                            modifier = Modifier
                                .clip(RoundedCornerShape(48.dp))
                                .size(22.dp)
                                .combinedClickable(
                                    enabled = !isListenTogetherGuest,
                                    onClick = { playerConnection.player.seekToPrevious() },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        playerConnection.player.seekTo(
                                            playerConnection.player.currentPosition - when (songDurationTimeSkip) {
                                                SongDurationTimeSkip.FIVE -> 5000
                                                SongDurationTimeSkip.TEN -> 10000
                                                SongDurationTimeSkip.FIFTEEN -> 15000
                                                SongDurationTimeSkip.TWENTY -> 20000
                                                SongDurationTimeSkip.TWENTYFIVE -> 25000
                                                SongDurationTimeSkip.THIRTY -> 30000
                                            }
                                        )
                                    }
                                )
                        )
                    }

                    if (!isListenTogetherGuest) {
                        HaloTransportButton(
                            onClick = {
                                maniacBurst.fire()
                                if (playbackState == STATE_ENDED) {
                                    playerConnection.replay()
                                } else {
                                    playerConnection.player.togglePlayPause()
                                }
                            },
                            tint = haloInk,
                            filled = true,
                            fillInk = haloInkInverse,
                            size = 52.dp,
                            // Maniac mode gives the transport the same jelly squish as the
                            // mini player, so play/pause feels identical in both places.
                            modifier = Modifier.maniacPress(depth = 0.88f),
                        ) {
                            Icon(
                                painter = painterResource(
                                    if (playbackState == STATE_ENDED) R.drawable.replay
                                    else if (isPlaying) R.drawable.pause
                                    else R.drawable.play
                                ),
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    } else {
                        HaloTransportButton(
                            onClick = {
                                playerConnection.setMuted(!playerConnection.isMuted.value)
                            },
                            tint = haloInk,
                            filled = true,
                            fillInk = haloInkInverse,
                            size = 52.dp,
                        ) {
                            Icon(
                                imageVector =
                                    if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                    else Icons.AutoMirrored.Rounded.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    HaloTransportButton(
                        onClick = {},
                        tint = haloInk,
                        enabled = canSkipNext && !isListenTogetherGuest,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.skip_next),
                            contentDescription = stringResource(R.string.next),
                            modifier = Modifier
                                .clip(RoundedCornerShape(48.dp))
                                .size(22.dp)
                                .combinedClickable(
                                    enabled = !isListenTogetherGuest,
                                    onClick = { playerConnection.player.seekToNext() },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        playerConnection.player.seekTo(
                                            playerConnection.player.currentPosition + when (songDurationTimeSkip) {
                                                SongDurationTimeSkip.FIVE -> 5000
                                                SongDurationTimeSkip.TEN -> 10000
                                                SongDurationTimeSkip.FIFTEEN -> 15000
                                                SongDurationTimeSkip.TWENTY -> 20000
                                                SongDurationTimeSkip.TWENTYFIVE -> 25000
                                                SongDurationTimeSkip.THIRTY -> 30000
                                            }
                                        )
                                    }
                                )
                        )
                    }

                    HaloTransportButton(
                        onClick = playerConnection.player::toggleRepeatMode,
                        tint = haloInk,
                        active = repeatMode != REPEAT_MODE_OFF,
                        enabled = !isListenTogetherGuest,
                    ) {
                        Icon(
                            painter = painterResource(
                                when (repeatMode) {
                                    REPEAT_MODE_OFF, REPEAT_MODE_ALL -> R.drawable.repeat
                                    REPEAT_MODE_ONE -> R.drawable.repeat_one
                                    else -> throw IllegalStateException()
                                }
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
        // In the Glass preset everything that floats over the artwork is frosted, so the transport
        // sits on the same glass as the cards on Home instead of bare on the photo.
        val glassChrome = LocalHaloStyle.current.preset == HaloPreset.GLASS
        // Spatial player: the transport becomes its own floating glass plane above the aurora.
        // The transform lives on the layer, so hit-testing follows the tilt and every button
        // stays exactly under its own pixels.
        val spatialFloat =
            if (spatial) Modifier.maniacSpatialFloat(playerTilt) else Modifier
        val haloControls: @Composable ColumnScope.(MediaMetadata) -> Unit = { metadata ->
            if (glassChrome) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                        .then(spatialFloat)
                        .haloGlass(HaloGlassSpec())
                        .padding(vertical = 10.dp),
                ) {
                    controlsContent(metadata)
                }
            } else if (spatial) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(spatialFloat),
                ) {
                    controlsContent(metadata)
                }
            } else {
                controlsContent(metadata)
            }
        }

        // The HALO backdrop choice is authoritative: picking "Artwork" shows the blurred
        // artwork even when the legacy player-background setting says something else.
        val effectivePlayerBackground = if (haloBackdrop == HaloPlayerBackdrop.ARTWORK) {
            PlayerBackgroundStyle.BLUR
        } else {
            playerBackground
        }

        // The queue covers the whole surface when it is open. Its own list is the only thing on
        // screen then, so every moving background layer is dropped: a backdrop that repaints
        // every frame under an opaque list was the cost that made scrolling the queue stutter.
        val queueCovering = queueSheetState.isExpanded

        // Motion is dropped while the app is behind another window: nothing on this page is on
        // screen then, so no frame and no animation clock is spent on it.
        val foreground = rememberHaloForeground()

        // Cover: the artwork is the whole surface, and the cover that usually sits in the middle
        // steps aside. The picture is clear at the top and softens towards the bottom, so the
        // eye reads the photo first and the words last. The change from sharp to soft is a long
        // slope and never an edge.
        val coverBackdrop = haloBackdrop == HaloPlayerBackdrop.COVER
        if (!queueCovering && coverBackdrop) {
            val url = mediaMetadata?.thumbnailUrl
            val isLocal = mediaMetadata?.isLocal == true

            Box(modifier = Modifier.fillMaxSize()) {
                // The sharp photo covers the whole screen, so the top is always bright.
                CoverPhotoBand(
                    thumbnailUrl = url,
                    isLocal = isLocal,
                    blur = 0.dp,
                    scale = 1.02f,
                    stops = listOf(0f to 1f),
                )

                if (haloCoverBlurOn) {
                    // Blur on: two more copies of the same photo, softer each time. Each copy only
                    // fades in below the music controls, so the top stays sharp and the blur grows
                    // downwards without a hard edge.
                    CoverPhotoBand(
                        thumbnailUrl = url,
                        isLocal = isLocal,
                        blur = 9.dp,
                        scale = 1.05f,
                        stops = listOf(0f to 0f, 0.52f to 0f, 0.84f to 1f, 1f to 1f),
                    )
                    CoverPhotoBand(
                        thumbnailUrl = url,
                        isLocal = isLocal,
                        blur = 20.dp,
                        scale = 1.08f,
                        stops = listOf(0f to 0f, 0.74f to 0f, 1f to 1f),
                    )
                }

                // A little dark only at the bottom, under the controls. The top stays bright,
                // with or without the blur.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.62f to Color.Transparent,
                                0.86f to Color.Black.copy(alpha = if (haloCoverBlurOn) 0.12f else 0.16f),
                                1f to Color.Black.copy(alpha = if (haloCoverBlurOn) 0.34f else 0.42f),
                            )
                        )
                )
            }
        }

        // No photo for this surface: one of the built-in lights sits under every control, so the
        // player never opens on a black page. While it is on, the older background styles stay
        // off: a blurred artwork or a gradient would paint over the chosen light.
        val haloPresetActive = !haloWallpaper && haloBackdrop == HaloPlayerBackdrop.HERO
        if (!queueCovering && !coverBackdrop && haloPresetActive) {
            HaloPresetBackdrop(
                preset = haloBackdropPreset,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (!queueCovering && haloWallpaper) {
            HaloWallpaper(
                modifier = Modifier.fillMaxSize(),
                version = haloHeroVersion,
                anchor = haloAnchor,
                anchorX = haloAnchorX,
                zoom = haloZoom,
                blurRadius = if (haloPlayerBlurEnabled) haloPlayerBlur.dp else 0.dp,
                darkness = (haloWallpaperDarkness + 0.14f).coerceAtMost(0.62f),
                scale = 1.18f,
                bottomScrim = true,
            )
        }

        if (foreground && !queueCovering && !coverBackdrop && motion) {
            // The player's surface becomes a slow aurora of the current artwork's dominant
            // colours, painted under every control by a single draw-phase Canvas. With the
            // spatial player on it is also layer one: it leans the other way, drifts against
            // the controls and is scaled past the edges so no border can ever show.
            ManiacAurora(
                colors = gradientColors,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (spatial) Modifier.maniacSpatialBackdrop(playerTilt) else Modifier
                    ),
            )
        }

        if (!queueCovering && !haloPresetActive && !coverBackdrop &&
            effectivePlayerBackground == PlayerBackgroundStyle.BLUR
        ) {
            // Black floor under the blurred artwork for the same reason as the wallpaper above.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )
            AsyncThumbnail(
                thumbnailUrl = mediaMetadata?.thumbnailUrl,
                isLocalImageThumbnail = mediaMetadata?.isLocal == true,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                // Blurred past recognition: a small bitmap is indistinguishable and the 100dp
                // blur then costs a fraction of what a full-screen one did, which is exactly what
                // the swipe animation needs free to stay smooth.
                downscaleForBlur = true,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(100.dp)
            )
        } else if (!queueCovering && !haloPresetActive && !coverBackdrop &&
            playerBackground == PlayerBackgroundStyle.GRADIENT && gradientColors.size >= 2
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(gradientColors))
            )
        }
        if (foreground && !queueCovering && !haloPresetActive && !coverBackdrop &&
            effectivePlayerBackground == PlayerBackgroundStyle.BLURMOV
        ) {
            val infiniteTransition = rememberInfiniteTransition(label = "")
            // Held as state rather than delegated in composition: the rotation is read inside the
            // layer block below, so the player is not recomposed on every frame of a 100 s turn.
            val rotation = infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(
                        durationMillis = 100000,
                        easing = FastOutSlowInEasing
                    ),
                    repeatMode = RepeatMode.Restart
                ), label = ""
            )
            AsyncThumbnail(
                thumbnailUrl = mediaMetadata?.thumbnailUrl,
                isLocalImageThumbnail = mediaMetadata?.isLocal == true,
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                // Blurred past recognition: a small bitmap is indistinguishable and the 100dp
                // blur then costs a fraction of what a full-screen one did, which is exactly what
                // the swipe animation needs free to stay smooth.
                downscaleForBlur = true,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(100.dp)
                    .alpha(0.8f)
                    .background(if (useBlackBackground) Color.Black.copy(alpha = 0.5f) else Color.Transparent)
                    .graphicsLayer { rotationZ = rotation.value }
            )

            if (showLyrics) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f))
                )
            }
        }
        when (LocalConfiguration.current.orientation) {
            Configuration.ORIENTATION_LANDSCAPE -> {
                Row(
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = queueSheetState.collapsedBound)
                ) {
                    // Lyrics sit beside the artwork where the screen is wide enough to give both
                    // a comfortable column instead of stacking cramped text on top of the cover.
                    val lyricsSideBySide = LocalConfiguration.current.screenWidthDp >= 700
                    Row(modifier = Modifier.weight(1f)) {
                        // In Cover mode the photo is the subject, so this cover is invisible.
                        // It stays composed on purpose: the tap sides (10 s skip), the double
                        // tap to like and the swipe to change song all live in it.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer { alpha = if (coverBackdrop) 0f else 1f }
                        ) {
                            Thumbnail(
                                sliderPositionProvider = { sliderPosition },
                                modifier = Modifier.nestedScroll(state.preUpPostDownNestedScrollConnection),
                                mediaMetadata = mediaMetadata ?: return@Row,
                                renderLyrics = !(showLyrics && lyricsSideBySide),
                                forceCover = lyricsSideBySide,
                                tilt = playerTilt,
                                onSwipeProgress = if (coverBackdrop) {
                                    { progress -> coverSwipe.floatValue = progress }
                                } else null,
                            )
                        }
                        if (showLyrics && lyricsSideBySide) {
                            Lyrics(
                                sliderPositionProvider = { sliderPosition },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                seekOnTap = haloGestures && haloTapLyricsSeek,
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
                    ) {
                        Spacer(Modifier.weight(1f))

                        mediaMetadata?.let {
                            haloControls(it)
                        }

                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            else -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                        .padding(bottom = queueSheetState.collapsedBound)
                ) {
                    // HALO stage: the wallpaper is the subject, so the artwork shrinks to a
                    // small cover on the left and the lyrics get their own column beside it.
                    // When the user's wallpaper is the subject, the cover never takes the stage:
                    // it becomes a small square on the left and the photo carries the middle.
                    val smallCover = coverSteppedAside
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // In Cover mode the photo is the subject, so this cover is invisible.
                        // It stays composed on purpose: the tap sides (10 s skip), the double
                        // tap to like and the swipe to change song all live in it.
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(if (smallCover) 0.42f else 1f)
                                .graphicsLayer { alpha = if (coverBackdrop) 0f else 1f }
                        ) {
                            Thumbnail(
                                sliderPositionProvider = { sliderPosition },
                                // The cover used to fill the whole column, which pushed the
                                // title, the slider and the transport off the bottom.
                                modifier = Modifier
                                    .fillMaxWidth(if (smallCover) 1f else 0.84f)
                                    .nestedScroll(state.preUpPostDownNestedScrollConnection),
                                showLyricsOnClick = true,
                                renderLyrics = false,
                                forceCover = smallCover,
                                tilt = playerTilt,
                                onSwipeProgress = if (coverBackdrop) {
                                    { progress -> coverSwipe.floatValue = progress }
                                } else null,
                                mediaMetadata = mediaMetadata ?: return@Row
                            )
                        }
                        if (showLyrics) {
                            Lyrics(
                                sliderPositionProvider = { sliderPosition },
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                                    .padding(horizontal = 14.dp),
                                seekOnTap = haloGestures && haloTapLyricsSeek,
                            )
                        }
                    }

                    mediaMetadata?.let {
                        haloControls(it)
                    }

                    Spacer(Modifier.height(18.dp))
                }
            }
        }

        if (nowPlayingEnable && !showLyrics) {
            // The add button in this bar opens the same picker the ⋮ menu does. It exists here so
            // a song can go into a playlist while it plays, without finding its row first.
            var showAddToPlaylist by remember { mutableStateOf(false) }
            val addToPlaylistMetadata = mediaMetadata
            if (showAddToPlaylist && addToPlaylistMetadata != null) {
                val addScope = rememberCoroutineScope()
                AddToPlaylistDialog(
                    navController = navController,
                    isVisible = true,
                    onGetSong = { playlist ->
                        database.transaction { insert(addToPlaylistMetadata) }
                        addScope.launch(Dispatchers.IO) {
                            playlist.playlist.browseId?.let {
                                YouTube.addToPlaylist(it, addToPlaylistMetadata.id)
                            }
                        }
                        listOf(addToPlaylistMetadata.id)
                    },
                    onDismiss = { showAddToPlaylist = false },
                )
            }
            Column(
                modifier = Modifier.fillMaxSize(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The actions are 40 dp targets, so the row is pulled in by half of the
                        // extra width: the glyphs still line up with the artwork below.
                        .padding(horizontal = PlayerHorizontalPadding - 11.dp)
                        .padding(top = nowPlayingPadding.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    PlayerBarAction(
                        icon = R.drawable.arrow_downward,
                        glyph = 18.dp,
                        color = onBackgroundColor.copy(alpha = 0.8f),
                        onClick = {
                            state.collapseSoft()
                        }
                    )

                    // One quiet, tracked line instead of a stacked title. The sheet is already
                    // the player, so this bar only has to name where the queue came from; a bold
                    // second title above the artwork made it read like a screen heading.
                    Text(
                        text = queueTitleText?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.now_playing),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        overflow = TextOverflow.Ellipsis,
                        color = onBackgroundColor.copy(alpha = 0.6f),
                        maxLines = 1,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )
                    // 22 dp rather than 18: the add glyph is drawn flat and low in its own
                    // viewport, so at equal boxes it read as the small one next to share.
                    PlayerBarAction(
                        icon = R.drawable.playlist_add,
                        glyph = 22.dp,
                        color = onBackgroundColor.copy(alpha = 0.8f),
                        onClick = { showAddToPlaylist = true },
                    )
                    PlayerBarAction(
                        icon = if (mediaMetadata?.isLocal == false) {
                            R.drawable.share
                        } else {
                            R.drawable.info
                        },
                        glyph = 18.dp,
                        color = onBackgroundColor.copy(alpha = 0.8f),
                        onClick = {
                            if (mediaMetadata?.isLocal == false) {
                                val intent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "https://music.youtube.com/watch?v=${mediaMetadata?.id}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                            } else {
                                showDetailsDialog = true
                            }
                        },
                    )
                }
            }
        }

        if (fullScreenLyrics) {
            Queue(
                state = queueSheetState,
                backgroundColor =
                    if (useBlackBackground) {
                        Color.Black
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                navController = navController,
                onBackgroundColor = onBackgroundColor,
            )
        }
    }
}

/**
 * The song title and artist names for one track. Cover mode paints two of these side by side
 * during a swipe, so the whole text block moves as one with the cover.
 */
@Composable
private fun TrackTextBlock(
    metadata: MediaMetadata,
    titleColor: Color,
    artistColor: Color,
    onTitleClick: (MediaMetadata) -> Unit,
    onArtistClick: (MediaMetadata, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        Text(
            text = metadata.title,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.15).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = titleColor,
            modifier = Modifier
                .basicMarquee()
                .clickable(
                    enabled = metadata.album != null && !metadata.isVideoSong || metadata.playlist?.id != null
                ) { onTitleClick(metadata) },
        )
        Row(modifier = Modifier.offset(y = 22.dp)) {
            if (metadata.explicit) {
                Icon(
                    painter = painterResource(R.drawable.explicit),
                    contentDescription = null,
                    tint = titleColor,
                    modifier = Modifier
                        .size(20.dp)
                        .padding(end = 1.dp)
                )
            }
            metadata.artists.fastForEachIndexed { index, artist ->
                Text(
                    text = artist.name.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.8.sp,
                    color = artistColor,
                    maxLines = 1,
                    modifier = Modifier.clickable(enabled = artist.id != null && !metadata.isLocal) {
                        onArtistClick(metadata, artist.id)
                    },
                )
                if (index != metadata.artists.lastIndex) {
                    Text(
                        text = ", ",
                        fontSize = 10.sp,
                        letterSpacing = 1.8.sp,
                        color = artistColor,
                    )
                }
            }
        }
    }
}

/**
 * One band of the Cover photo: the same picture at one blur level, shown only between the
 * positions in [stops]. Each stop is a fraction of the height with an alpha, so a band can fade in
 * and out instead of ending at an edge. Stacked bands read as one gradual blur.
 */
@Composable
private fun CoverPhotoBand(
    thumbnailUrl: String?,
    isLocal: Boolean,
    blur: Dp,
    scale: Float,
    stops: List<Pair<Float, Float>>,
) {
    // A gradient needs at least two stops, so a single stop is spread over the whole height.
    // Without this the draw call throws "needs >= 2 number of colors" and the app stops.
    val entries = if (stops.size == 1) listOf(0f to stops.first().second, 1f to stops.first().second) else stops
    val mask = entries.map { (position, alpha) ->
        position to Color.Black.copy(alpha = alpha)
    }.toTypedArray()

    AsyncThumbnail(
        thumbnailUrl = thumbnailUrl,
        isLocalImageThumbnail = isLocal,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        downscaleForBlur = blur > 0.dp,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(if (blur > 0.dp) Modifier.blur(blur) else Modifier)
            .drawWithContent {
                drawContent()
                drawRect(
                    brush = Brush.verticalGradient(colorStops = mask),
                    blendMode = BlendMode.DstIn,
                )
            },
    )
}

/**
 * One action in the player's top bar: a fixed 40 dp touch target around an icon. Each glyph fills a
 * different part of its own 24 dp viewport (share is tall, playlist-add is flat), so the caller
 * passes the size that makes this one look the same as its neighbours. Target, colour and spacing
 * are identical for all of them.
 */
@Composable
private fun PlayerBarAction(
    icon: Int,
    glyph: Dp,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            painter = painterResource(icon),
            contentDescription = null,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(color),
            modifier = Modifier.size(glyph),
        )
    }
}
