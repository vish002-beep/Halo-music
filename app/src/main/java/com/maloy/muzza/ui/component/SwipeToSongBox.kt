package com.maloy.muzza.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import com.maloy.muzza.LocalPlayerConnection
import com.maloy.muzza.R
import com.maloy.muzza.models.MediaMetadata
import com.maloy.muzza.ui.halo.LocalManiacMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import com.maloy.muzza.ui.halo.haloToast

@Composable
fun SwipeToSongBox(
    modifier: Modifier = Modifier,
    mediaItem: MediaItem,
    content: @Composable BoxScope.() -> Unit
) {
    val ctx = LocalContext.current
    val player = LocalPlayerConnection.current
    val scope = rememberCoroutineScope()
    val offset = remember { mutableFloatStateOf(0f) }
    val threshold = 300f

    // Maniac mode: the row stretches toward the finger like it is magnetised, the action pill
    // glows as the pull grows, and a committed swipe lifts the cover off the row in an arc.
    val maniac = LocalManiacMode.current
    val flyAnim = remember { Animatable(0f) }
    var flyUrl by remember { mutableStateOf<String?>(null) }
    val flyCover: () -> Unit = {
        if (maniac) {
            val url = (mediaItem.localConfiguration?.tag as? MediaMetadata)?.thumbnailUrl
            if (!url.isNullOrEmpty()) {
                flyUrl = url
                scope.launch {
                    flyAnim.snapTo(0f)
                    flyAnim.animateTo(
                        1f,
                        tween(durationMillis = 560, easing = FastOutSlowInEasing),
                    )
                    flyUrl = null
                }
            }
        }
    }

    val dragState = rememberDraggableState { delta ->
        offset.floatValue = (offset.floatValue + delta).coerceIn(-threshold, threshold)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .draggable(
                orientation = Orientation.Horizontal,
                state = dragState,
                onDragStopped = {
                    when {
                        offset.floatValue >= threshold -> {
                            flyCover()
                            player?.playNext(listOf(mediaItem))
                            ctx.haloToast(R.string.play_next)
                            reset(offset, scope)
                        }

                        offset.floatValue <= -threshold -> {
                            flyCover()
                            player?.addToQueue(listOf(mediaItem))
                            ctx.haloToast(R.string.add_to_queue)
                            reset(offset, scope)
                        }

                        else -> reset(offset, scope)
                    }
                }
            )
    ) {
        if (offset.floatValue != 0f) {
            val (iconRes, bg, tint, align) = if (offset.floatValue > 0)
                Quadruple(
                    R.drawable.playlist_play,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary,
                    Alignment.CenterStart
                ) else
                Quadruple(
                    R.drawable.queue_music,
                    MaterialTheme.colorScheme.primary,
                    MaterialTheme.colorScheme.onPrimary,
                    Alignment.CenterEnd
                )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .align(Alignment.Center)
                    .background(bg),
                contentAlignment = align
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(horizontal = 18.dp)
                        .size(46.dp)
                        .graphicsLayer {
                            if (maniac) {
                                val pull = (abs(offset.floatValue) / threshold).coerceIn(0f, 1f)
                                scaleX = 1f + pull * 0.28f
                                scaleY = 1f + pull * 0.28f
                                alpha = 0.55f + pull * 0.45f
                            }
                        }
                        .background(
                            if (maniac) tint.copy(alpha = 0.22f) else Color.Transparent,
                            RoundedCornerShape(50),
                        ),
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(horizontal = 6.dp)
                            .size(30.dp)
                            .alpha(0.9f),
                        tint = tint
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .graphicsLayer {
                    if (maniac) {
                        val pull = (abs(offset.floatValue) / threshold).coerceIn(0f, 1f)
                        scaleX = 1f - pull * 0.02f
                        scaleY = 1f + pull * 0.06f
                        rotationZ = offset.floatValue / threshold * 1.2f
                    }
                }
                .offset { IntOffset(offset.floatValue.roundToInt(), 0) }
                .fillMaxWidth()
                .background(if (offset.floatValue != 0f) MaterialTheme.colorScheme.surface else Color.Transparent),
            content = content
        )

        // The cover that peels off the row and arcs toward the top of the screen on commit.
        flyUrl?.let { url ->
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset { IntOffset((offset.floatValue * 0.3f).roundToInt(), 0) }
                    .graphicsLayer {
                        val p = flyAnim.value
                        translationX = 90f * density * p
                        translationY = -190f * density * p
                        scaleX = 1f - 0.55f * p
                        scaleY = 1f - 0.55f * p
                        rotationZ = 14f * p
                        alpha = (1f - p).coerceIn(0f, 1f)
                    }
                    .padding(start = 22.dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                AsyncThumbnail(
                    thumbnailUrl = url,
                    isLocalImageThumbnail = false,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

@Composable
fun SwipeToSongBoxWitchMediaMetadata(
    modifier: Modifier = Modifier,
    onRemove: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val offset = remember { mutableFloatStateOf(0f) }
    val threshold = 300f

    // The red reveal sits under the row, so it is only composed once the row has actually been
    // pulled aside. Keeping it composed for every settled row drew a full-width plate and an icon
    // under each one, and that extra fill was paid on every frame of a scroll.
    val revealed by remember { derivedStateOf { offset.floatValue > 0f } }

    val dragState = rememberDraggableState { delta ->
        offset.floatValue = (offset.floatValue + delta).coerceIn(0f, threshold)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .draggable(
                orientation = Orientation.Horizontal,
                state = dragState,
                onDragStopped = {
                    when {
                        offset.floatValue >= threshold -> {
                            onRemove()
                            ctx.haloToast(R.string.remove_from_queue)
                            reset(offset, scope)
                        }
                        else -> reset(offset, scope)
                    }
                }
            )
    ) {
        if (revealed) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .align(Alignment.Center)
                    .background(Color.Red),
                contentAlignment = Alignment.CenterStart
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.delete),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .size(30.dp)
                        .alpha(0.9f),
                    tint = Color.White
                )
            }
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offset.floatValue.roundToInt(), 0) }
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceContainer),
            content = content
        )
    }
}

private fun reset(offset: MutableState<Float>, scope: CoroutineScope) {
    scope.launch {
        animate(
            initialValue = offset.value,
            targetValue = 0f,
            animationSpec = tween(durationMillis = 300)
        ) { value, _ -> offset.value = value }
    }
}

data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)