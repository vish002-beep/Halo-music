package com.maloy.muzza.ui.wrap

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

/**
 * The year in covers, cut like a short social edit.
 *
 * The edit runs for [EDIT_DURATION_MS] and shows one cover at a time, full screen, changing every
 * [CUT_MS] milliseconds. Each cut zooms a little, in or out, so the change reads as motion and not
 * as a slide show. A thin line at the top counts the six seconds.
 *
 * When the six seconds end the cuts stop and the card holds the answer: the five most-played
 * covers, in a 3 + 2 block, and nothing else.
 *
 * Sound: the wrap theme (see [rememberWrapSoundtrack]) plays under the story, and the toggle here
 * only mutes it. The story owns that song; this page never starts or restarts anything.
 *
 * Reduced motion skips the cuts and shows the top five straight away.
 */
@Composable
internal fun WrapMontagePage(
    stats: WrapStats,
    reduceMotion: Boolean,
    onSkip: () -> Unit,
    soundtrack: WrapSoundtrackState? = null,
) {
    val all = remember(stats) { stats.soundtrack }
    if (all.isEmpty()) return
    val top = remember(all) { all.take(TOP_COVERS) }
    val stream = remember(all) { all.take(EDIT_COVERS) }

    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current

    // Covers are drawn full screen, so that is the size they are decoded at.
    val screenPx = remember(configuration.screenWidthDp) {
        with(density) { configuration.screenWidthDp.dp.roundToPx() }.coerceAtLeast(360)
    }

    // Warm the cache before the first cut, so a fast cut never shows an empty frame.
    DisposableEffect(stream, screenPx) {
        val loader = context.imageLoader
        val requests = (stream + top).distinctBy { it.id }.mapNotNull { song ->
            val url = song.artworkUrl?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            runCatching {
                loader.enqueue(
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(screenPx, screenPx)
                        .build()
                )
            }.getOrNull()
        }
        onDispose { requests.forEach { runCatching { it.dispose() } } }
    }

    var skipped by remember { mutableStateOf(false) }
    var cut by remember(stream) { mutableIntStateOf(0) }
    var progress by remember(stream) { mutableFloatStateOf(0f) }
    var settled by remember(stream, reduceMotion) { mutableStateOf(reduceMotion) }

    // One cover every CUT_MS, then the top five. Six seconds in total.
    LaunchedEffect(stream, reduceMotion) {
        if (reduceMotion) {
            settled = true
            progress = 1f
            return@LaunchedEffect
        }
        val cuts = (EDIT_DURATION_MS / CUT_MS).toInt().coerceAtLeast(1)
        while (isActive && cut < cuts) {
            progress = (cut + 1).toFloat() / cuts
            delay(CUT_MS)
            cut += 1
        }
        settled = true
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (settled) {
            TopFiveCard(stats = stats, top = top, screenPx = screenPx, reduceMotion = reduceMotion)
        } else {
            val song = stream[cut % stream.size]
            // Alternate the zoom direction, so consecutive cuts do not look the same.
            val zoom by animateFloatAsState(
                targetValue = if (cut % 2 == 0) 1.10f else 1.02f,
                animationSpec = tween(
                    durationMillis = CUT_MS.toInt() + 120,
                    easing = LinearOutSlowInEasing,
                ),
                label = "montage-zoom",
            )

            Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
                AsyncImage(
                    model = remember(song.artworkUrl, screenPx) {
                        ImageRequest.Builder(context)
                            .data(song.artworkUrl)
                            .size(screenPx, screenPx)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoom
                            scaleY = zoom
                        },
                )

                // The scrim keeps the header and the song name readable on any cover.
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    WrapMidnight.copy(alpha = 0.72f),
                                    WrapMidnight.copy(alpha = 0.06f),
                                    WrapMidnight.copy(alpha = 0.72f),
                                )
                            )
                        )
                )

                Column(modifier = Modifier.fillMaxSize()) {
                    MontageHeader(
                        progress = progress,
                        soundtrack = soundtrack,
                        onSkip = {
                            if (!skipped) {
                                skipped = true
                                onSkip()
                            }
                        },
                    )

                    Spacer(Modifier.weight(1f))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = WrapSpace.gutter, vertical = 20.dp)
                    ) {
                        Text(
                            text = song.title,
                            style = WrapType.display,
                            color = WrapIvory,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        song.artist?.let { artist ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = artist,
                                style = WrapType.label,
                                color = WrapChampagne,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The kicker, the sound toggle, the skip, and the line that counts the six seconds. */
@Composable
private fun MontageHeader(
    progress: Float,
    soundtrack: WrapSoundtrackState?,
    onSkip: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = WrapSpace.gutter, end = 8.dp, top = 14.dp),
        ) {
            WrapKicker("The year in covers")
            Spacer(Modifier.weight(1f))
            if (soundtrack?.available == true) {
                TextButton(
                    onClick = soundtrack::toggle,
                    contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                    Text(
                        text = if (soundtrack.muted) "Sound off" else "Sound on",
                        style = WrapType.caption,
                        color = WrapIvory.copy(alpha = 0.65f),
                    )
                }
            }
            TextButton(
                onClick = onSkip,
                contentPadding = PaddingValues(horizontal = 6.dp),
            ) {
                Text(
                    text = "Skip",
                    style = WrapType.caption,
                    color = WrapChampagne,
                )
            }
        }

        // The edit's own clock: one thin line, filled as the six seconds run out.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = WrapSpace.gutter, end = WrapSpace.gutter, top = 8.dp)
                .height(1.dp)
                .background(WrapIvory.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .height(1.dp)
                    .background(WrapEmber.copy(alpha = 0.9f))
            )
        }
    }
}

/** The answer the edit ends on: the five most-played covers. */
@Composable
private fun TopFiveCard(
    stats: WrapStats,
    top: List<WrapSong>,
    screenPx: Int,
    reduceMotion: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Top 5 of your ${stats.edition}")
        }

        Spacer(Modifier.height(10.dp))

        WrapReveal(reduceMotion, 60) {
            Text(
                text = "The five that stayed.",
                style = WrapType.display,
                color = WrapIvory,
            )
        }

        Spacer(Modifier.weight(1f))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            top.chunked(3).forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEachIndexed { columnIndex, song ->
                        val rank = rowIndex * 3 + columnIndex + 1
                        TopCoverCell(
                            song = song,
                            rank = rank,
                            delayMillis = 120 + (rank - 1) * 70,
                            screenPx = screenPx,
                            reduceMotion = reduceMotion,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f),
                        )
                    }
                    repeat(3 - row.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 520) {
            Text(
                text = "Five songs. Countless moments.",
                style = WrapType.body,
                color = WrapIvory.copy(alpha = 0.75f),
            )
        }
    }
}

/** One cover of the final five, with its rank and a short arrival of its own. */
@Composable
private fun TopCoverCell(
    song: WrapSong,
    rank: Int,
    delayMillis: Int,
    screenPx: Int,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var visible by remember(song.id) { mutableStateOf(false) }
    LaunchedEffect(song.id, reduceMotion) {
        if (reduceMotion) {
            visible = true
            return@LaunchedEffect
        }
        delay(delayMillis.toLong())
        visible = true
    }
    val fraction by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 420),
        label = "top-cover-arrival",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = fraction
                translationY = (1f - fraction) * 10f
            }
            .clip(RoundedCornerShape(2.dp))
            .background(WrapEspresso)
    ) {
        AsyncImage(
            model = remember(song.artworkUrl, screenPx) {
                ImageRequest.Builder(context)
                    .data(song.artworkUrl)
                    .size(screenPx, screenPx)
                    .build()
            },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WrapMidnight.copy(alpha = 0f),
                            WrapMidnight.copy(alpha = 0.85f),
                        )
                    )
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(
                text = rank.toString(),
                style = WrapType.caption,
                color = WrapChampagne,
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = song.title,
                style = WrapType.caption,
                color = WrapIvory,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** How many covers stay on the card at the end. */
private const val TOP_COVERS = 5

/** How many different covers the edit cuts through. */
private const val EDIT_COVERS = 40

/** The length of the whole edit, from the first cut to the top five. */
private const val EDIT_DURATION_MS = 6_000L

/** One cover on screen. A few hundred milliseconds: fast, but each picture is seen. */
private const val CUT_MS = 200L
