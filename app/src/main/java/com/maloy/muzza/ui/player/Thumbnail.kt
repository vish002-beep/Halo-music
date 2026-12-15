package com.maloy.muzza.ui.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player.STATE_ENDED
import com.maloy.muzza.LocalListenTogetherManager
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.constants.HaloDoubleTapLikeKey
import com.maloy.muzza.constants.HaloGesturesKey
import com.maloy.muzza.constants.HaloSwipeTrackKey
import com.maloy.muzza.constants.HaloTapLyricsSeekKey
import com.maloy.muzza.constants.PlayerHorizontalPadding
import com.maloy.muzza.constants.PlayerStyle
import com.maloy.muzza.constants.PlayerStyleKey
import com.maloy.muzza.constants.ShowLyricsKey
import com.maloy.muzza.constants.SwipeThumbnailKey
import com.maloy.muzza.constants.ThumbnailCornerRadiusV2Key
import com.maloy.muzza.extensions.togglePlayPause
import com.maloy.muzza.models.MediaMetadata
import com.maloy.muzza.ui.component.AsyncThumbnail
import com.maloy.muzza.ui.component.Lyrics
import com.maloy.muzza.ui.halo.LocalManiacMode
import com.maloy.muzza.ui.halo.LocalSpatialPlayer
import com.maloy.muzza.ui.halo.ManiacGloss
import com.maloy.muzza.ui.halo.ManiacHaloRing
import com.maloy.muzza.ui.halo.ManiacTilt
import com.maloy.muzza.ui.halo.maniacTiltDrag
import com.maloy.muzza.ui.halo.rememberHaloAmplitude
import com.maloy.muzza.ui.halo.rememberManiacTilt
import com.maloy.muzza.utils.DEFAULT_COVER_DECODE_PX
import com.maloy.muzza.utils.rememberEnumPreference
import com.maloy.muzza.utils.rememberPreference
import com.maloy.muzza.utils.prefetchCover
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Share of the cover a drag has to end past before the player actually skips. Below it the artwork
 * springs back to the current track; a 10% nudge is no longer enough to change song.
 */
private const val SWIPE_COMMIT_FRACTION = 0.22f

/**
 * The last cover the player painted, kept for the life of the process. A brand-new player
 * composition (opening the sheet, turning the phone) has no "previous track" state to fall back
 * on, and without this its first frame would draw the incoming artwork over nothing at all.
 */
private var lastPaintedCoverUrl: String? = null

@Composable
fun Thumbnail(
    sliderPositionProvider: () -> Long?,
    modifier: Modifier = Modifier,
    mediaMetadata: MediaMetadata,
    showLyricsOnClick: Boolean = false,
    // On wide layouts the lyrics are shown in their own pane next to the artwork, so the
    // artwork must not also draw them (that would duplicate the whole lyric sheet).
    renderLyrics: Boolean = true,
    // Keeps the cover on screen while lyrics are open, so the HALO player can show a small
    // cover beside the lyric pane instead of hiding the artwork entirely.
    forceCover: Boolean = false,
    // The full player's shared tilt, handed down when Maniac mode or the 3D Spatial Player is on
    // so the artwork moves with the backdrop and the controls. Null means the cover owns its own.
    tilt: ManiacTilt? = null,
    // Normalised horizontal swipe offset in real time (-1 = full width to the left, +1 = right).
    // Cover mode uses it to slide the song and artist text with the finger.
    onSwipeProgress: ((Float) -> Unit)? = null,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val currentView = LocalView.current
    val listenTogetherManager = LocalListenTogetherManager.current
    val isGuest = listenTogetherManager?.isInRoom == true && !listenTogetherManager.isHost

    val error: PlaybackException? by playerConnection.finalError.collectAsState()
    var showLyrics by rememberPreference(ShowLyricsKey, false)
    val swipeThumbnail by rememberPreference(SwipeThumbnailKey, true)
    val haloGestures by rememberPreference(HaloGesturesKey, true)
    val haloSwipeTrack by rememberPreference(HaloSwipeTrackKey, true)
    val haloDoubleTapLike by rememberPreference(HaloDoubleTapLikeKey, true)
    val haloTapLyricsSeek by rememberPreference(HaloTapLyricsSeekKey, true)
    val thumbnailCornerRadiusV2 by rememberPreference(ThumbnailCornerRadiusV2Key, 3)
    val (playerStyle) = rememberEnumPreference(PlayerStyleKey, defaultValue = PlayerStyle.NEW)

    // Maniac mode: gyroscope/touch tilt, the glossy sheen that follows it and the audio halo.
    // All three register nothing when the mode is off, and every sensor is released by its own
    // DisposableEffect as soon as the player leaves composition.
    val maniac = LocalManiacMode.current
    val spatial = LocalSpatialPlayer.current
    // Both modes tilt the hero; only Maniac draws the audio halo.
    val motion = maniac || spatial
    val ownTilt = rememberManiacTilt(motion && tilt == null)
    val maniacTilt = tilt ?: ownTilt
    val haloAmplitude = rememberHaloAmplitude(
        audioSessionId = playerConnection.player.audioSessionId,
        isPlaying = isPlaying,
        enabled = maniac,
    )

    val thumbnailAlpha by animateFloatAsState(
        targetValue = if (showLyrics && !forceCover) 0.6f else 1f,
        animationSpec = tween(300),
        label = "thumbnailAlpha"
    )

    val thumbnailScale by animateFloatAsState(
        targetValue = when {
            (showLyrics && !forceCover) || !isPlaying -> 1.0f
            else -> 1.1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "thumbnailScale"
    )

    var showSeekEffect by remember { mutableStateOf(false) }
    var seekDirection by remember { mutableStateOf("") }
    // A counter rather than the flag itself: two quick double taps have to restart the hint
    // instead of the second one landing while the first hint is still on screen.
    var seekEffectTick by remember { mutableIntStateOf(0) }

    // Double tap on a side of the artwork moves ten seconds inside the song that is playing. The
    // target is clamped to the track's own duration, so a tap near either end stays in this song
    // instead of spilling into the next or previous one.
    val onSeekByDoubleTap: (Boolean) -> Unit = { forward ->
        val player = playerConnection.player
        val duration = player.duration
        val target = player.currentPosition + if (forward) 10_000L else -10_000L
        player.seekTo(
            target.coerceIn(0L, duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
        )
        seekDirection = if (forward) "+10s" else "-10s"
        seekEffectTick++
    }

    DisposableEffect(showLyrics) {
        currentView.keepScreenOn = showLyrics
        onDispose { currentView.keepScreenOn = false }
    }

    Box(modifier = modifier) {
        AnimatedVisibility(
            visible = (!showLyrics || forceCover) && error == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            BoxWithConstraints(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = PlayerHorizontalPadding)
            ) {
                val widthPx = constraints.maxWidth.toFloat()
                val spacingPx = with(LocalDensity.current) { 40.dp.toPx() }
                val itemWidth = widthPx + spacingPx
                // A flick has to travel before it counts as a skip, so a twitch is ignored.
                val minimumSwipePx = with(LocalDensity.current) { 40.dp.toPx() }
                val density = LocalDensity.current.density

                // The gesture and the settle animation are kept apart: the drag writes
                // [dragOffset] once per pointer event, a settle animates [settleOffset]. Both
                // are read only inside graphicsLayer below, so a swipe or a settle repaints the
                // covers instead of recomposing them on every frame.
                var dragOffset by remember { mutableFloatStateOf(0f) }
                val settleOffset = remember { Animatable(0f) }
                var settling by remember { mutableStateOf(false) }
                // A commit in flight owns the screen: the request already went to the player, so
                // the neighbour cover has to stay put until the animation finishes.
                var committing by remember { mutableStateOf(false) }
                // Which neighbour the current covers are making room for (-1 next, 1 previous).
                var incoming by remember { mutableIntStateOf(0) }
                // The cover we are leaving. It is kept on screen for the whole settle so the
                // player's own metadata change cannot swap the artwork mid-animation.
                var outgoing by remember { mutableStateOf<MediaMetadata?>(null) }
                var movingToNext by remember { mutableStateOf(false) }
                // The cover that was on screen before the current one. It is painted underneath
                // the live cover until that one has actually loaded, so a slow image after a swipe
                // shows the artwork we came from instead of an empty square.
                var shownCover by remember { mutableStateOf(mediaMetadata) }
                var prefetchedNeighbours by remember { mutableStateOf("") }
                // Rolling horizontal speed of the drag: a quick short flick counts as a swipe even
                // when it does not travel far, which is what "one short swipe" should feel like.
                var dragVelocity by remember { mutableFloatStateOf(0f) }
                var lastDragAt by remember { mutableStateOf(0L) }
                var settleJob by remember { mutableStateOf<Job?>(null) }
                val coroutineScope = rememberCoroutineScope()
                val context = LocalContext.current

                // Report the live offset of the covers (drag and settle alike) so the title
                // section can move with the finger in real time.
                val swipeProgressCallback by rememberUpdatedState(onSwipeProgress)
                LaunchedEffect(widthPx) {
                    snapshotFlow {
                        if (widthPx > 0f) (dragOffset + settleOffset.value) / widthPx else 0f
                    }.collect { progress -> swipeProgressCallback?.invoke(progress) }
                }

                var lockedPrevMetadata by remember { mutableStateOf<MediaMetadata?>(null) }
                var lockedNextMetadata by remember { mutableStateOf<MediaMetadata?>(null) }

                // The cover of the track that is playing is warmed as soon as it starts, so it is
                // already decoded when the player swaps to it.
                LaunchedEffect(mediaMetadata?.thumbnailUrl) {
                    context.prefetchCover(mediaMetadata?.thumbnailUrl)
                }

                // Also keyed on [settling]: the neighbours used to be captured once per track, so
                // after the first swipe the player held the wrong ones and the next swipe was
                // squashed against a cover that no longer existed.
                LaunchedEffect(mediaMetadata, settling) {
                    if (!settling) {
                        val player = playerConnection.player
                        val prevIndex = player.previousMediaItemIndex
                        val nextIndex = player.nextMediaItemIndex

                        lockedPrevMetadata = if (prevIndex != -1) {
                            player.getMediaItemAt(prevIndex).localConfiguration?.tag as? MediaMetadata
                        } else null

                        lockedNextMetadata = if (nextIndex != -1) {
                            player.getMediaItemAt(nextIndex).localConfiguration?.tag as? MediaMetadata
                        } else null

                        // Both neighbours are decoded ahead of the gesture: this is what makes the
                        // incoming cover appear as the swipe starts instead of a beat later.
                        // The pair is only warmed when it actually changed, so finishing a settle
                        // does not queue the same two requests again on every frame of it.
                        val neighbourKey =
                            "${lockedPrevMetadata?.thumbnailUrl}|${lockedNextMetadata?.thumbnailUrl}"
                        if (neighbourKey != prefetchedNeighbours) {
                            prefetchedNeighbours = neighbourKey
                            context.prefetchCover(lockedPrevMetadata?.thumbnailUrl)
                            context.prefetchCover(lockedNextMetadata?.thumbnailUrl)
                        }
                    }
                }

                // Resolved during composition, not in an effect: the first frame that draws a new
                // track already has the previous artwork under it. An effect runs after that
                // frame, which is why the cover used to blink empty for a beat after a skip.
                val previousCover = remember(mediaMetadata.id) {
                    val previous = shownCover?.takeIf { it.id != mediaMetadata.id }
                    shownCover = mediaMetadata
                    mediaMetadata.thumbnailUrl
                        ?.takeIf { it.isNotEmpty() }
                        ?.let { lastPaintedCoverUrl = it }
                    previous
                }

                val onCoverTap: () -> Unit = {
                    when {
                        playbackState == STATE_ENDED -> {
                            playerConnection.player.seekTo(0, 0)
                            playerConnection.player.playWhenReady = true
                        }

                        playerStyle == PlayerStyle.OLD && showLyricsOnClick -> {
                            showLyrics = !showLyrics
                        }

                        isGuest -> {
                            playerConnection.isMuted
                        }

                        else -> {
                            playerConnection.player.togglePlayPause()
                        }
                    }
                }

                val renderCoverUrl: @Composable (String?, Float) -> Unit = { coverUrl, baseOffset ->
                    val coverModifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .graphicsLayer {
                            // Read here, at draw time, so a moving cover repaints without being
                            // recomposed on every frame of the drag or the settle.
                            val xOffset = baseOffset + dragOffset + settleOffset.value
                            translationX = xOffset
                            // Card-deck depth: the leaving cover turns away on its Y axis and
                            // shrinks into the distance while the incoming one swings back to
                            // flat, so a swipe reads as physical movement rather than two flat
                            // images sliding past each other.
                            val progress =
                                if (widthPx > 0f) (xOffset / widthPx).coerceIn(-1f, 1f) else 0f
                            val travel = abs(progress)
                            val depth = 1f - travel * 0.12f
                            // The full lean the Tilt range setting allows, drawn 1:1. The sensor
                            // is what was calmed down, not the angle the artwork may reach.
                            rotationY = -progress * 22f + if (motion) maniacTilt.rotationY else 0f
                            rotationX = if (motion) maniacTilt.rotationX else 0f
                            // A longer camera than the first pass: a 20° lean no longer throws the
                            // near edge far ahead of the far one.
                            cameraDistance = if (motion) 14f * density else 16f * density
                            scaleX = thumbnailScale * depth
                            scaleY = thumbnailScale * depth
                            alpha = thumbnailAlpha * (1f - travel * 0.18f)
                        }
                        .clip(RoundedCornerShape(thumbnailCornerRadiusV2 * 2))
                        .then(
                            // One tap in the middle is play/pause. A double tap on either side
                            // of the artwork seeks ten seconds inside the current song, the way
                            // a video player does; the middle keeps double-tap-to-like.
                            if (haloGestures && !isGuest) {
                                Modifier.pointerInput(
                                    playbackState,
                                    playerStyle,
                                    showLyricsOnClick,
                                    haloDoubleTapLike,
                                ) {
                                    detectTapGestures(
                                        onTap = { onCoverTap() },
                                        onDoubleTap = { tap ->
                                            val width = size.width.toFloat()
                                            when {
                                                tap.x < width * 0.35f -> onSeekByDoubleTap(false)
                                                tap.x > width * 0.65f -> onSeekByDoubleTap(true)
                                                haloDoubleTapLike -> playerConnection.toggleLike()
                                            }
                                        },
                                    )
                                }
                            } else {
                                Modifier.clickable(onClick = onCoverTap)
                            }
                        )
                        // A vertical pull leans the cover; taps, double taps and the horizontal
                        // skip swipe are untouched because this only observes and never consumes.
                        .then(if (maniac) Modifier.maniacTiltDrag(maniacTilt) else Modifier)

                    Box(modifier = coverModifier) {
                        AsyncThumbnail(
                            thumbnailUrl = coverUrl,
                            isLocalImageThumbnail = false,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            // The prefetcher stores the same size under the same key, and there is no
                            // crossfade: both are what make the cover be there on the first frame of
                            // the swipe instead of fading in from blank afterwards.
                            crossfade = false,
                            decodeSizePx = DEFAULT_COVER_DECODE_PX,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(thumbnailCornerRadiusV2 * 2))
                        )
                        if (maniac) {
                            ManiacHaloRing(
                                amplitude = haloAmplitude,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        if (motion) {
                            ManiacGloss(
                                tilt = maniacTilt,
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                    }
                }

                val renderCover: @Composable (MediaMetadata, Float) -> Unit = { metadata, baseOffset ->
                    renderCoverUrl(metadata.thumbnailUrl, baseOffset)
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(isGuest, swipeThumbnail, haloGestures, haloSwipeTrack) {
                            if (isGuest || !haloGestures || !haloSwipeTrack || !swipeThumbnail) {
                                return@pointerInput
                            }
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    if (committing) return@detectHorizontalDragGestures
                                    // A settle still in flight freezes where it is and the new
                                    // drag continues from there, so the cover never jumps.
                                    settleJob?.cancel()
                                    settleJob = null
                                    settling = false
                                    dragOffset = 0f
                                    dragVelocity = 0f
                                    lastDragAt = 0L
                                },
                                onDragCancel = {
                                    if (committing) return@detectHorizontalDragGestures
                                    settleJob = coroutineScope.launch {
                                        settling = true
                                        settleOffset.animateTo(
                                            -dragOffset,
                                            spring(stiffness = Spring.StiffnessLow),
                                        )
                                        dragOffset = 0f
                                        settleOffset.snapTo(0f)
                                        incoming = 0
                                        dragVelocity = 0f
                                        settling = false
                                    }
                                },
                                onHorizontalDrag = { _, dragAmount ->
                                    if (committing) return@detectHorizontalDragGestures
                                    // Written straight into state on the input thread: no
                                    // coroutine, no allocation, no dispatch per touch event.
                                    val next = dragOffset + dragAmount
                                    val travelled = settleOffset.value + next
                                    dragOffset = when {
                                        travelled > 0 && lockedPrevMetadata == null -> next * 0.2f
                                        travelled < 0 && lockedNextMetadata == null -> next * 0.2f
                                        else -> next
                                    }
                                    val direction = when {
                                        travelled < 0f && lockedNextMetadata != null -> -1
                                        travelled > 0f && lockedPrevMetadata != null -> 1
                                        else -> 0
                                    }
                                    if (direction != incoming) incoming = direction
                                    val now = android.os.SystemClock.uptimeMillis()
                                    if (lastDragAt != 0L) {
                                        val dt = (now - lastDragAt).coerceIn(1L, 64L)
                                        val instant = dragAmount / dt * 1000f
                                        dragVelocity = dragVelocity * 0.55f + instant * 0.45f
                                    }
                                    lastDragAt = now
                                },
                                onDragEnd = {
                                    if (committing) return@detectHorizontalDragGestures
                                    settleJob = coroutineScope.launch {
                                        settling = true
                                        // A swipe only commits when it ends clearly in one
                                        // direction. Sliding out and back onto the current cover
                                        // is a change of mind, not a skip: the row springs home
                                        // and stays on the track that is playing. A quick flick
                                        // still counts, but it has to actually travel first.
                                        val travelled = settleOffset.value + dragOffset
                                        val pastThreshold =
                                            abs(travelled) > widthPx * SWIPE_COMMIT_FRACTION
                                        val flicked = abs(dragVelocity) > 900f &&
                                                abs(travelled) > minimumSwipePx
                                        val canGoNext = travelled < 0f && lockedNextMetadata != null
                                        val canGoPrev = travelled > 0f && lockedPrevMetadata != null

                                        val commitNext = canGoNext && (pastThreshold || flicked)
                                        val commitPrev = canGoPrev && (pastThreshold || flicked)

                                        if (commitNext || commitPrev) {
                                            committing = true
                                            outgoing = mediaMetadata
                                            movingToNext = commitNext
                                            // The player moves first, so its metadata swap lands
                                            // while the old cover is still the one on screen and
                                            // the neighbour is already decoded behind it.
                                            if (commitNext) {
                                                playerConnection.player.seekToNext()
                                            } else {
                                                playerConnection.player.seekToPreviousMediaItem()
                                            }
                                            settleOffset.animateTo(
                                                (if (commitNext) -itemWidth else itemWidth) -
                                                        dragOffset,
                                                tween(220),
                                            )
                                            dragOffset = 0f
                                            settleOffset.snapTo(0f)
                                            incoming = 0
                                            outgoing = null
                                            committing = false
                                        } else {
                                            settleOffset.animateTo(
                                                -dragOffset,
                                                spring(stiffness = Spring.StiffnessLow),
                                            )
                                            dragOffset = 0f
                                            settleOffset.snapTo(0f)
                                            incoming = 0
                                        }
                                        dragVelocity = 0f
                                        settling = false
                                    }
                                }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val leaving = outgoing
                    if (leaving != null) {
                        // Commit in flight: both covers are driven by the same offset, so the
                        // leaving artwork slides off and the cover that is already on screen
                        // arrives behind it instead of loading in after the player swaps tracks.
                        val neighbour = if (movingToNext) lockedNextMetadata else lockedPrevMetadata
                        renderCover(leaving, 0f)
                        if (neighbour != null) {
                            renderCover(
                                neighbour,
                                if (movingToNext) itemWidth else -itemWidth,
                            )
                        }
                    } else {
                        // Backstop: the artwork we came from stays visible underneath until the
                        // live cover paints, so a slow load is never an empty square. When this
                        // is a fresh composition with no previous track in memory, the last cover
                        // the app painted stands in for it.
                        val backstopUrl = previousCover?.thumbnailUrl
                            ?: lastPaintedCoverUrl?.takeIf { it != mediaMetadata.thumbnailUrl }
                        if (!backstopUrl.isNullOrEmpty()) {
                            renderCoverUrl(backstopUrl, 0f)
                        }
                        if (incoming == -1 && lockedNextMetadata != null) {
                            renderCover(lockedNextMetadata!!, itemWidth)
                        }
                        if (incoming == 1 && lockedPrevMetadata != null) {
                            renderCover(lockedPrevMetadata!!, -itemWidth)
                        }
                        renderCover(mediaMetadata, 0f)
                    }
                }
            }
        }

        LaunchedEffect(seekEffectTick) {
            if (seekEffectTick > 0) {
                showSeekEffect = true
                delay(650)
                showSeekEffect = false
            }
        }
        AnimatedVisibility(
            visible = showSeekEffect,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                text = seekDirection,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(8.dp)
            )
        }

        AnimatedVisibility(
            visible = showLyrics && renderLyrics && error == null,
            enter = fadeIn() + expandHorizontally(expandFrom = Alignment.CenterHorizontally),
            exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally),
            modifier = Modifier.fillMaxSize()
        ) {
            Lyrics(
                sliderPositionProvider = sliderPositionProvider,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                seekOnTap = haloGestures && haloTapLyricsSeek,
            )
        }

        AnimatedVisibility(
            visible = error != null,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut() + slideOutVertically { it / 2 },
            modifier = Modifier
                .padding(32.dp)
                .align(Alignment.Center)
        ) {
            error?.let { playbackException ->
                PlaybackError(
                    error = playbackException,
                    retry = { playerConnection.player.prepare() },
                )
            }
        }
    }
}
