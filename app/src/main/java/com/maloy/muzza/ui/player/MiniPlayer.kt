package com.maloy.muzza.ui.player

import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.ui.halo.HaloGlassSpec
import com.maloy.muzza.ui.halo.LocalHaloStyle
import com.maloy.muzza.ui.halo.haloGlass

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.maloy.muzza.LocalListenTogetherManager
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.constants.MiniPlayerHeight
import com.maloy.muzza.constants.MiniPlayerStyle
import com.maloy.muzza.constants.MiniPlayerStyleKey
import com.maloy.muzza.constants.ThumbnailCornerRadius
import com.maloy.muzza.extensions.togglePlayPause
import com.maloy.muzza.listentogether.RoomRole
import com.maloy.muzza.models.MediaMetadata
import com.maloy.muzza.ui.component.AsyncThumbnail
import com.maloy.muzza.ui.halo.HaloStripProgress
import com.maloy.muzza.ui.halo.ManiacBurstHost
import com.maloy.muzza.ui.halo.ManiacBurstState
import com.maloy.muzza.ui.halo.maniacPress
import com.maloy.muzza.ui.halo.maniacScreenEnter
import com.maloy.muzza.utils.rememberEnumPreference
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@SuppressLint("UseOfNonLambdaOffsetOverload")
@Composable
fun MiniPlayer(
    // Lambdas, not values: the progress bar reads them in the draw phase, so a playback tick
    // repaints three pixels instead of recomposing the strip and the screen behind it.
    position: () -> Long,
    duration: () -> Long,
    modifier: Modifier = Modifier,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsState()
    val playbackState by playerConnection.playbackState.collectAsState()
    val error by playerConnection.error.collectAsState()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsState()
    val canSkipNext by playerConnection.canSkipNext.collectAsState()
    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsState()
    val currentSong by playerConnection.currentSong.collectAsState(initial = null)
    val isMuted by playerConnection.isMuted.collectAsState()
    val listenTogetherManager = LocalListenTogetherManager.current
    val listenTogetherRoleState = listenTogetherManager?.role?.collectAsState(initial = RoomRole.GUEST)
    val isListenTogetherGuest = listenTogetherRoleState?.value == RoomRole.GUEST

    val currentView = LocalView.current
    val layoutDirection = LocalLayoutDirection.current
    var offsetX by remember { mutableFloatStateOf(0f) }
    // Derived, not read straight off the drag: any composition read of [offsetX] invalidated this
    // whole strip (cover, marquee, buttons) on every touch event, which is what made a swipe on
    // the mini player stutter instead of following the finger.
    val dragHint by remember { derivedStateOf { offsetX.absoluteValue > 50f } }
    val draggingBackwards by remember { derivedStateOf { offsetX > 0f } }

    val (miniPlayerStyle) = rememberEnumPreference(
        MiniPlayerStyleKey,
        defaultValue = MiniPlayerStyle.NEW
    )

    // Maniac mode: the strip itself springs in, buttons squish under the finger and a play/like
    // tap throws a short particle burst. Bursts are driven by a counter, so only the tap pays.
    val burst = remember { ManiacBurstState() }

    if (miniPlayerStyle == MiniPlayerStyle.NEW) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(MiniPlayerHeight)
                .maniacScreenEnter()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                .pointerInput(isListenTogetherGuest, Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            if (isListenTogetherGuest) {
                                return@detectHorizontalDragGestures
                            }
                        },
                        onDragCancel = {
                            if (!isListenTogetherGuest) {
                                offsetX = 0f
                            }
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            if (!isListenTogetherGuest) {
                                val adjustedDragAmount =
                                    if (layoutDirection == LayoutDirection.Rtl) -dragAmount else dragAmount
                                offsetX += adjustedDragAmount
                            }
                        },
                        onDragEnd = {
                            if (!isListenTogetherGuest) {
                                val threshold = 0.15f * currentView.width

                                when {
                                    offsetX > threshold && canSkipPrevious -> {
                                        playerConnection.player.seekToPreviousMediaItem()
                                    }

                                    offsetX < -threshold && canSkipNext -> {
                                        playerConnection.player.seekToNext()
                                    }
                                }
                                offsetX = 0f
                            }
                        }
                    )
                }
        ) {
            ManiacBurstHost(
                state = burst,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.matchParentSize(),
            )
            if (LocalHaloStyle.current.preset == HaloPreset.GLASS) {
                // The mini player is on every screen, so in the Glass preset it is a floating
                // frosted capsule instead of a strip of paint under the feed.
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .haloGlass(HaloGlassSpec(corner = 26f), fillBoost = 0.18f),
                )
            }
            HaloStripProgress(
                position = position,
                duration = duration,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .align(Alignment.BottomCenter),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    // Draw-phase translation: dragging moves the strip without relaying out the
                    // cover, the marquee and the transport on every pointer event.
                    .graphicsLayer { translationX = offsetX }
                    .padding(end = 12.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    mediaMetadata?.let {
                        MiniMediaInfo(
                            mediaMetadata = it,
                            error = error,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
                IconButton(
                    modifier = Modifier.maniacPress(),
                    onClick = {
                        burst.fire()
                        playerConnection.toggleLike()
                        currentSong?.song?.localToggleLike()
                    }
                ) {
                    Icon(
                        painter = if (currentSong?.song?.liked == true) painterResource(R.drawable.favorite) else painterResource(
                            R.drawable.favorite_border
                        ),
                        tint = if (currentSong?.song?.liked == true) MaterialTheme.colorScheme.error else LocalContentColor.current,
                        contentDescription = null
                    )
                }
                if (!isListenTogetherGuest) {
                    IconButton(
                        modifier = Modifier.maniacPress(),
                        onClick = {
                            burst.fire()
                            if (playbackState == Player.STATE_ENDED) {
                                playerConnection.replay()
                            } else {
                                playerConnection.player.togglePlayPause()
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (playbackState == Player.STATE_ENDED) {
                                    R.drawable.replay
                                } else if (isPlaying) {
                                    R.drawable.pause
                                } else {
                                    R.drawable.play
                                },
                            ),
                            contentDescription = null,
                        )
                    }
                } else {
                    IconButton(
                        onClick = { playerConnection.setMuted(!playerConnection.isMuted.value) },
                    ) {
                        Icon(
                            imageVector =
                                if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                        )
                    }
                }
            }
            if (dragHint) {
                Box(
                    modifier = Modifier
                        .align(if (draggingBackwards) Alignment.CenterStart else Alignment.CenterEnd)
                        .padding(horizontal = 16.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            if (draggingBackwards) R.drawable.skip_previous else R.drawable.skip_next
                        ),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(MiniPlayerHeight)
                .maniacScreenEnter()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
        ) {
            HaloStripProgress(
                position = position,
                duration = duration,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 5.dp)
                    .align(Alignment.BottomCenter),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = modifier
                    .fillMaxSize()
                    .padding(end = 6.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    mediaMetadata?.let {
                        MiniMediaInfo(
                            mediaMetadata = it,
                            error = error,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }

                IconButton(
                    enabled = canSkipNext && !isListenTogetherGuest,
                    onClick = playerConnection::seekToPrevious
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_previous),
                        contentDescription = null,
                        modifier = Modifier
                            .size(26.dp)
                    )
                }

                if (!isListenTogetherGuest) {
                    IconButton(
                        onClick = {
                            if (playbackState == Player.STATE_ENDED) {
                                playerConnection.player.seekTo(0, 0)
                                playerConnection.player.playWhenReady = true
                            } else {
                                playerConnection.player.togglePlayPause()
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(
                                if (playbackState == Player.STATE_ENDED) {
                                    R.drawable.replay
                                } else if (isPlaying) {
                                    R.drawable.pause
                                } else {
                                    R.drawable.play
                                },
                            ),
                            contentDescription = null,
                        )
                    }
                } else {
                    IconButton(
                        onClick = { playerConnection.isMuted },
                    ) {
                        Icon(
                            imageVector =
                                if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff
                                else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                        )
                    }
                }

                IconButton(
                    enabled = canSkipNext && !isListenTogetherGuest,
                    onClick = playerConnection::seekToNext
                ) {
                    Icon(
                        painter = painterResource(R.drawable.skip_next),
                        contentDescription = null,
                        modifier = Modifier
                            .size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MiniMediaInfo(
    mediaMetadata: MediaMetadata,
    error: PlaybackException?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(6.dp)) {
            AsyncThumbnail(
                thumbnailUrl = mediaMetadata.thumbnailUrl,
                isLocalImageThumbnail = mediaMetadata.isLocal,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier
                    .size(48.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(ThumbnailCornerRadius))
            )
            androidx.compose.animation.AnimatedVisibility(
                visible = error != null,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    Modifier
                        .size(48.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(ThumbnailCornerRadius)
                        )
                ) {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier
                            .align(Alignment.Center)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            AnimatedContent(
                targetState = mediaMetadata.title,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "",
            ) { title ->
                Text(
                    text = title,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.basicMarquee(),
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (mediaMetadata.explicit) {
                    Icon(
                        painter = painterResource(R.drawable.explicit),
                        contentDescription = null,
                        modifier = Modifier
                            .size(20.dp)
                            .padding(end = 4.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }

                AnimatedContent(
                    targetState = mediaMetadata.artists.joinToString { it.name },
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "",
                ) { artists ->
                    Text(
                        text = artists,
                        color = MaterialTheme.colorScheme.secondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee(),
                    )
                }
            }
        }
    }
}
