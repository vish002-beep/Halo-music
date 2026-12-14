package com.maloy.muzza.ui.wrap

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import kotlinx.coroutines.delay

/**
 * The close of the story.
 *
 * The year stands behind the words as many covers, not one: up to [OUTRO_COVERS] small squares
 * drift up very slowly at a low opacity, like the pages of a photo album seen through the dark.
 * They cost one small decode each, they are cached by URL, and they never blur.
 *
 * The text arrives in one soft sequence: every block fades in with a 6 dp rise, about 80 ms after
 * the one above it, so the whole letter is readable in about a second and a half.
 */
@Composable
internal fun WrapOutroPage(
    stats: WrapStats,
    reduceMotion: Boolean,
    onContinue: () -> Unit,
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val wash by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 1_500),
        label = "outro-wash",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WrapMidnight)
    ) {
        OutroCoverCloud(
            songs = stats.soundtrack,
            reduceMotion = reduceMotion,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.26f * wash },
        )

        // The scrim keeps every line readable, whatever colours the covers carry.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            WrapMidnight.copy(alpha = 0.72f),
                            WrapMidnight.copy(alpha = 0.88f),
                            WrapMidnight,
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = WrapSpace.gutter, vertical = 22.dp),
        ) {
            OutroReveal(reduceMotion, 0) {
                WrapKicker("The end of ${stats.edition}")
            }

            Spacer(Modifier.height(16.dp))

            OutroReveal(reduceMotion, 70) {
                Text(
                    text = "Thank you for listening.",
                    style = WrapType.hero,
                    color = WrapIvory,
                )
            }

            Spacer(Modifier.height(20.dp))

            OutroReveal(reduceMotion, 140) {
                WrapHairline(Modifier.width(44.dp), color = WrapEmber.copy(alpha = 0.7f))
            }

            Spacer(Modifier.height(22.dp))

            OutroReveal(reduceMotion, 220) {
                Text(
                    text = "Thank you for spending your ${stats.edition} with HALO. Every song " +
                        "you played, every artist you discovered, every little moment you spent " +
                        "here — I am grateful HALO got to be a small part of your journey.",
                    style = WrapType.body,
                    color = WrapIvory,
                )
            }

            Spacer(Modifier.height(16.dp))

            OutroReveal(reduceMotion, 300) {
                Text(
                    text = "I built HALO hoping it would become more than just another music " +
                        "app. I hope it found a little place in your everyday life.",
                    style = WrapType.body,
                    color = WrapIvory.copy(alpha = 0.80f),
                )
            }

            Spacer(Modifier.height(16.dp))

            OutroReveal(reduceMotion, 380) {
                Text(
                    text = "Here is to a beautiful ${stats.edition + 1}. May it be your best " +
                        "year yet.",
                    style = WrapType.body,
                    color = WrapIvory,
                )
            }

            Spacer(Modifier.height(28.dp))

            OutroReveal(reduceMotion, 460) {
                WrapHairline()
            }

            Spacer(Modifier.height(16.dp))

            OutroReveal(reduceMotion, 540) {
                Column {
                    Text(
                        text = "With love and gratitude,",
                        style = WrapType.caption,
                        color = WrapChampagne,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Vishranth",
                        style = WrapType.value,
                        color = WrapIvory,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "THE DEVELOPER BEHIND HALO",
                        style = WrapType.caption,
                        color = WrapChampagne.copy(alpha = 0.75f),
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            OutroReveal(reduceMotion, 620) {
                TextButton(
                    onClick = onContinue,
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Text(
                        text = "Keep the memory",
                        style = WrapType.label,
                        color = WrapEmber,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = WrapEmber,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * Many covers, very quiet, moving behind the letter.
 *
 * The collage is [OUTRO_COLUMNS] tall columns of small squares. Neighbouring columns travel in
 * opposite directions and each one repeats its own covers twice, so the movement wraps without a
 * jump and never shows an empty strip. Each square is one small decode, cached by URL.
 *
 * Reduced motion holds the same collage still.
 */
@Composable
private fun OutroCoverCloud(
    songs: List<WrapSong>,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    val urls = remember(songs) {
        songs.mapNotNull { it.artworkUrl?.takeIf(String::isNotBlank) }
            .distinct()
            .take(OUTRO_COVERS)
    }
    if (urls.isEmpty()) return

    // Every column takes every OUTRO_COLUMNS'th cover, so the columns never repeat the same tile.
    val columns = remember(urls) {
        List(OUTRO_COLUMNS) { column ->
            urls.filterIndexed { index, _ -> index % OUTRO_COLUMNS == column }
        }
    }

    Row(
        modifier = modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(OUTRO_GAP),
    ) {
        columns.forEachIndexed { index, columnUrls ->
            OutroDriftColumn(
                urls = columnUrls,
                down = index % 2 == 1,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * One column of the collage, rolling slowly. The covers are drawn twice, one copy under the other:
 * when the column has moved by the height of one copy it looks exactly as it did at the start, so
 * the loop is seamless. [down] sends the column the other way, so the wall reads as movement and
 * not as one sliding sheet.
 */
@Composable
private fun OutroDriftColumn(
    urls: List<String>,
    down: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
) {
    if (urls.isEmpty()) return
    val context = LocalContext.current

    val drift = if (reduceMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "outro-cloud").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = if (down) OUTRO_DOWN_MS else OUTRO_UP_MS,
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "outro-cloud-drift",
        )
    }

    BoxWithConstraints(modifier = modifier.clipToBounds()) {
        // Every tile is square and as wide as the column, so the height of one copy of the
        // covers is known before layout. No measurement is needed and the loop has no seam.
        val gapPx = with(LocalDensity.current) { OUTRO_GAP.roundToPx() }
        val span = urls.size * (constraints.maxWidth + gapPx).toFloat()

        Column(
            modifier = Modifier
                .graphicsLayer {
                    translationY = if (down) -span + span * drift.value else -span * drift.value
                },
            verticalArrangement = Arrangement.spacedBy(OUTRO_GAP),
        ) {
            // Two copies: while one copy leaves the screen the other one takes its place.
            repeat(2) {
                urls.forEach { url ->
                    AsyncImage(
                        model = remember(url) {
                            ImageRequest.Builder(context)
                                .data(url)
                                .size(OUTRO_TILE_PX, OUTRO_TILE_PX)
                                .build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )
                }
            }
        }
    }
}

/**
 * The outro's own arrival: one long, soft fade with a 6 dp rise, and only a short pause between
 * the blocks. The words are readable within about a second and a half.
 */
@Composable
private fun OutroReveal(
    reduceMotion: Boolean,
    delayMillis: Int,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) {
            visible = true
            return@LaunchedEffect
        }
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    val fraction by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 700,
            easing = LinearOutSlowInEasing,
        ),
        label = "outro-reveal",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = fraction
                translationY = (1f - fraction) * 6f
            }
    ) {
        content()
    }
}

/** How many covers stand behind the letter. */
private const val OUTRO_COVERS = 40

private const val OUTRO_COLUMNS = 4

private val OUTRO_GAP = 6.dp

/** Tiles are small: the collage is a texture, not a gallery. */
private const val OUTRO_TILE_PX = 360

/** How long a column takes to roll through one copy of its covers. */
private const val OUTRO_UP_MS = 42_000
private const val OUTRO_DOWN_MS = 56_000
