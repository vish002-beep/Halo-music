package com.maloy.muzza.ui.wrap

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.maloy.muzza.constants.AccountNameKey
import com.maloy.muzza.utils.rememberPreference
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

/** Which card the story is showing. Cards are ordered once the statistics are known. */
private enum class WrapPage {
    Letter,
    Montage,
    Journey,
    Artist,
    Song,
    Album,
    Rhythm,
    ListeningAge,
    Personality,
    Soundtrack,
    Outro,
    Poster,
}

/**
 * HALO WRAP, developer preview.
 *
 * The preview never writes the annual launch state: it always opens edition 2026, and the real
 * keys are untouched. When the year has no counted plays it shows sample numbers and says so.
 */
@Composable
fun HaloWrapScreen(
    navController: NavController,
    edition: Int? = null,
    viewModel: HaloWrapViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val demoRequested by viewModel.demoRequested.collectAsState()
    val previewMode by viewModel.preview.collectAsState()
    val frozen by viewModel.archived.collectAsState()
    val (accountName, _) = rememberPreference(AccountNameKey, "")

    // A link or a notification carries the edition it wants. Without one this is the developer
    // preview, which stays on the current edition and writes nothing.
    LaunchedEffect(edition) { viewModel.open(edition) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WrapMidnight)
    ) {
        val current = stats
        when {
            loading -> CircularProgressIndicator(
                color = WrapEmber,
                modifier = Modifier.align(Alignment.Center),
            )

            current == null -> Text(
                text = "Your recap could not be built.",
                color = WrapIvory,
                modifier = Modifier.align(Alignment.Center),
            )

            else -> WrapStory(
                stats = current,
                name = accountName.trim(),
                demoRequested = demoRequested,
                previewMode = previewMode,
                frozen = frozen,
                onToggleDemo = { viewModel.load(useDemo = !demoRequested) },
                onReset = viewModel::resetPreview,
                onClose = { navController.navigateUp() },
            )
        }
    }
}

@Composable
private fun WrapStory(
    stats: WrapStats,
    name: String,
    demoRequested: Boolean,
    previewMode: Boolean,
    frozen: Boolean,
    onToggleDemo: () -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
) {
    val pages = remember(stats) {
        buildList {
            add(WrapPage.Letter)
            if (stats.soundtrack.size >= 3) add(WrapPage.Montage)
            add(WrapPage.Journey)
            if (stats.topArtistName != null) add(WrapPage.Artist)
            if (stats.topSong != null) add(WrapPage.Song)
            if (stats.topAlbumTitle != null) add(WrapPage.Album)
            add(WrapPage.Rhythm)
            if (stats.listeningAge != null) add(WrapPage.ListeningAge)
            if (stats.personality != null) add(WrapPage.Personality)
            if (stats.soundtrack.isNotEmpty()) add(WrapPage.Soundtrack)
            add(WrapPage.Outro)
            add(WrapPage.Poster)
        }
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    // The footer and the page branch depend on the settled page only. Reading it through a
    // derived value keeps a half-finished swipe from recomposing the story around the pager.
    val currentPage by remember(pages) { derivedStateOf { pagerState.currentPage } }
    val isLast = currentPage == pages.lastIndex
    val page = pages.getOrNull(currentPage)
    val context = LocalContext.current

    // One quiet theme under the whole story. It is the wrap's own clip, not the listener's
    // music, and it keeps playing from the letter to the poster.
    val soundtrack = rememberWrapSoundtrack()

    // Respect the system "remove animations" setting: the story still works, it only stops
    // moving. Decorative motion must never fight a listener who asked for less of it.
    val reduceMotion = rememberWrapReduceMotion()

    // One quiet colour from the year's most-played cover, computed off the main thread once and
    // then reused by every card, so the background never shifts mid-story.
    val artworkUrl = stats.topSong?.artworkUrl
    val tint by produceState<Color?>(initialValue = null, artworkUrl) {
        value = WrapTints.tintFor(context, artworkUrl)
    }

    // The souvenir is the end of the story, so that is the moment the numbers are frozen. The
    // archive then shows what was celebrated, not what has been listened to since. The preview
    // never freezes: testing must not change the real annual state.
    LaunchedEffect(pagerState.currentPage, stats, previewMode) {
        if (pages.getOrNull(pagerState.currentPage) != WrapPage.Poster) return@LaunchedEffect
        if (previewMode || stats.isDemo) return@LaunchedEffect
        if (HaloWrapSnapshots.freeze(context, stats)) {
            HaloWrapEligibility.markCompleted(context, stats.edition)
        }
    }

    // The outro does not start the year's most-played song: the wrap theme that is already
    // playing carries the story to its end, so the listener's own music is never replaced.

    WrapBackdrop(reduceMotion = reduceMotion) {
        CompositionLocalProvider(LocalWrapTint provides tint) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars)
            ) {
                WrapTopBar(
                    edition = stats.edition,
                    label = when {
                        previewMode -> "PREVIEW"
                        frozen -> "SAVED"
                        else -> null
                    },
                    onClose = onClose,
                )

                HorizontalPager(
                    state = pagerState,
                    key = { index -> pages[index] },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { index ->
                    // A card fades and settles as it arrives, so the story reads one beat at a
                    // time instead of sliding past like a carousel. The offset is read inside the
                    // layer block, so a swipe does not recompose the page on every frame.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (!reduceMotion) {
                                    val distance = ((pagerState.currentPage - index) +
                                        pagerState.currentPageOffsetFraction).absoluteValue
                                    val eased = distance.coerceIn(0f, 1f)
                                    alpha = 1f - eased * 0.8f
                                    val scale = 1f - eased * 0.05f
                                    scaleX = scale
                                    scaleY = scale
                                    translationY = eased * 36f
                                }
                            }
                    ) {
                        when (pages[index]) {
                            WrapPage.Letter -> WrapLetterPage(name, stats, reduceMotion)
                            WrapPage.Montage -> WrapMontagePage(
                                stats = stats,
                                reduceMotion = reduceMotion,
                                soundtrack = soundtrack,
                                onSkip = {
                                    if (currentPage < pages.lastIndex) {
                                        scope.launch {
                                            pagerState.animateScrollToPage(currentPage + 1)
                                        }
                                    }
                                },
                            )
                            WrapPage.Journey -> WrapListeningPage(stats, reduceMotion)
                            WrapPage.Artist -> WrapArtistPage(stats, reduceMotion)
                            WrapPage.Song -> WrapSongPage(stats, reduceMotion)
                            WrapPage.Album -> WrapAlbumPage(stats, reduceMotion)
                            WrapPage.Rhythm -> WrapRhythmPage(stats, reduceMotion)
                            WrapPage.ListeningAge -> WrapListeningAgePage(stats, reduceMotion)
                            WrapPage.Personality -> WrapPersonalityPage(stats, reduceMotion)
                            WrapPage.Soundtrack -> WrapSoundtrackPage(stats, reduceMotion)
                            WrapPage.Outro -> WrapOutroPage(
                                stats = stats,
                                reduceMotion = reduceMotion,
                                onContinue = {
                                    scope.launch { pagerState.animateScrollToPage(pages.lastIndex) }
                                },
                            )

                            WrapPage.Poster -> PosterPage(
                                stats = stats,
                                name = name,
                                onClose = onClose,
                            )
                        }
                    }
                }

                // The outro and the poster own the whole screen on purpose. A row of buttons under
                // an emotional message makes it feel like a form.
                if (page != WrapPage.Outro && page != WrapPage.Poster) {
                    WrapFooter(
                        pageCount = pages.size,
                        currentPage = currentPage,
                        isLast = isLast,
                        isDemo = stats.isDemo,
                        demoRequested = demoRequested,
                        onToggleDemo = onToggleDemo,
                        onReset = onReset,
                        onNext = {
                            if (isLast) onClose()
                            else scope.launch {
                                pagerState.animateScrollToPage(currentPage + 1)
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WrapTopBar(edition: Int, label: String?, onClose: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = WrapSpace.gutter, end = 10.dp, top = 6.dp)
    ) {
        Text(
            text = "HALO WRAP $edition",
            style = WrapType.kicker,
            color = WrapChampagne,
        )
        Spacer(Modifier.weight(1f))
        if (label != null) {
            Text(
                text = label,
                style = WrapType.caption,
                color = WrapIvory.copy(alpha = 0.42f),
            )
            Spacer(Modifier.width(6.dp))
        }
        IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = WrapIvory.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun WrapFooter(
    pageCount: Int,
    currentPage: Int,
    isLast: Boolean,
    isDemo: Boolean,
    demoRequested: Boolean,
    onToggleDemo: () -> Unit,
    onReset: () -> Unit,
    onNext: () -> Unit,
) {
    val progress by animateFloatAsState(
        targetValue = if (pageCount <= 1) 1f else currentPage.toFloat() / (pageCount - 1),
        animationSpec = tween(durationMillis = 420),
        label = "wrap-progress",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = WrapSpace.gutter, end = 12.dp, top = 8.dp, bottom = 6.dp)
    ) {
        if (isDemo) {
            Text(
                text = "SAMPLE NUMBERS, NOT YOUR LISTENING.",
                style = WrapType.kicker,
                color = WrapEmber.copy(alpha = 0.85f),
            )
            Spacer(Modifier.height(8.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${(currentPage + 1).toString().padStart(2, '0')} / " +
                    pageCount.toString().padStart(2, '0'),
                style = WrapType.caption,
                color = WrapChampagne,
            )
            Spacer(Modifier.width(14.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(WrapIvory.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(WrapEmber.copy(alpha = 0.9f))
                )
            }
            TextButton(onClick = onNext) {
                Text(
                    text = if (isLast) "Finish" else "Next",
                    style = WrapType.label,
                    color = WrapIvory,
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = WrapChampagne,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        if (isDemo || demoRequested) {
            Row {
                TextButton(onClick = onToggleDemo) {
                    Text(
                        text = if (demoRequested) "Use my real data" else "Show sample numbers",
                        style = WrapType.caption,
                        color = WrapChampagne,
                    )
                }
                TextButton(onClick = onReset) {
                    Text(
                        text = "Reset preview",
                        style = WrapType.caption,
                        color = WrapIvory.copy(alpha = 0.45f),
                    )
                }
            }
        }
    }
}

/**
 * The shareable souvenir. It is drawn only when this page is reached, and it can be saved to the
 * gallery or sent through the Android sharesheet.
 */
@Composable
private fun PosterPage(
    stats: WrapStats,
    name: String,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var poster by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(stats, name) {
        // Drawing the poster needs about 8 MB. On a small phone that can fail, and a failed
        // souvenir must say so instead of closing the app.
        val drawn = runCatching { HaloWrapPoster.render(context, stats, name) }.getOrNull()
        poster = drawn
        if (drawn == null) status = "The poster could not be drawn on this device."
    }

    val saveNow: () -> Unit = {
        val bitmap = poster
        if (bitmap != null) {
            scope.launch {
                val saved = runCatching {
                    HaloWrapPoster.saveToGallery(context, bitmap, stats.edition)
                }.getOrNull()
                status = if (saved != null) "Saved to Pictures / HALO WRAP"
                else "Could not save the poster"
            }
        }
    }

    val storagePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) saveNow() else status = "Allow storage access to save the poster."
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WrapKicker("Your ${stats.edition} souvenir")
            Spacer(Modifier.weight(1f))
            if (stats.isDemo) {
                Text(
                    text = "SAMPLE",
                    style = WrapType.caption,
                    color = WrapEmber.copy(alpha = 0.85f),
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val bitmap = poster
            if (bitmap == null) {
                CircularProgressIndicator(color = WrapEmber)
            } else {
                // One wrapper per bitmap, not one per recomposition.
                val image = remember(bitmap) { bitmap.asImageBitmap() }
                Image(
                    bitmap = image,
                    contentDescription = "Your HALO WRAP poster",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp))
                        .border(
                            BorderStroke(1.dp, WrapIvory.copy(alpha = 0.10f)),
                            RoundedCornerShape(6.dp),
                        ),
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = WrapIvory,
                    contentColor = WrapMidnight,
                ),
                onClick = {
                    val needsPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.WRITE_EXTERNAL_STORAGE,
                        ) != PackageManager.PERMISSION_GRANTED

                    if (needsPermission) {
                        storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        saveNow()
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Save to gallery",
                    style = WrapType.label,
                    color = WrapMidnight,
                )
            }
            OutlinedButton(
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                border = BorderStroke(1.dp, WrapChampagne.copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = WrapIvory),
                onClick = {
                    val bitmap = poster ?: return@OutlinedButton
                    scope.launch {
                        val opened = runCatching {
                            HaloWrapPoster.share(context, bitmap, stats.edition)
                        }.getOrDefault(false)
                        if (!opened) status = "Could not open the share sheet"
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = "Share your year",
                    style = WrapType.label,
                    color = WrapIvory,
                )
            }
        }

        status?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                text = it,
                style = WrapType.caption,
                color = WrapIvory.copy(alpha = 0.6f),
            )
        }

        TextButton(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Close",
                color = WrapIvory.copy(alpha = 0.55f),
                style = WrapType.label,
            )
        }
    }
}
