package com.maloy.muzza.ui.halo

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.maloy.muzza.R
import com.maloy.muzza.constants.AccountNameKey
import com.maloy.muzza.constants.HaloPersonalizeTipKey
import com.maloy.muzza.constants.HeroImageVersionKey
import com.maloy.muzza.utils.rememberPreference
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * The top of the home feed.
 *
 * There is deliberately no card here: the wallpaper is painted by the screen itself, edge to edge,
 * and this header floats on top of it. That keeps the image continuous behind the greeting and
 * under the chrome instead of sitting inside a rounded box.
 *
 * The line under the greeting is the listener's own name. When there is none yet the header asks
 * for it once, in place, instead of showing a slogan nobody asked for.
 */
@Composable
fun HaloHomeHeader(
    scrollProgress: () -> Float,
    onCustomize: () -> Unit,
    onSurprise: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val (accountName, onAccountNameChange) = rememberPreference(AccountNameKey, "")

    // On the first launch after install, one short hint says where the look is changed. It points
    // at the palette button and goes away by itself, so it never becomes part of the page.
    val (tipSeen, onTipSeen) = rememberPreference(HaloPersonalizeTipKey, false)
    var tipVisible by remember { mutableStateOf(!tipSeen) }
    LaunchedEffect(tipVisible) {
        if (tipVisible) {
            delay(9000L)
            tipVisible = false
            onTipSeen(true)
        }
    }

    var showNameDialog by remember { mutableStateOf(false) }
    var draftName by remember { mutableStateOf("") }

    // The top of Home is always dark: either the wallpaper photo under its scrim or the ink band
    // painted when no photo is set. So the header text is always light.
    val onHero = Color.White
    val onHeroMuted = Color.White.copy(alpha = 0.78f)

    val greeting = rememberGreeting()
    val name = accountName.trim()

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("What should HALO call you?") },
            text = {
                Column {
                    Text(
                        text = "Your name stays on this device and only greets you on Home.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = draftName,
                        onValueChange = { draftName = it.take(24) },
                        singleLine = true,
                        label = { Text("Your name") },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAccountNameChange(draftName.trim())
                    showNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Not now") }
            },
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            // Read in the draw phase: scrolling changes the layer's alpha without restarting
            // this composable, which is what used to make the home feed stutter.
            .graphicsLayer { alpha = (1f - scrollProgress().coerceIn(0f, 1f) * 1.7f).coerceIn(0f, 1f) }
            .padding(start = 22.dp, end = 18.dp, top = 8.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // A single rule that runs across the photograph and fades out instead of a bar or a
        // panel: the image stays uninterrupted, and the line is enough to hold the top of the
        // screen together. The name is no longer repeated here — the app bar above already says
        // HALO, and two wordmarks on one screen read as a mistake.
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.30f),
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                            )
                        )
                    )
            )
            Spacer(Modifier.width(10.dp))

            // Bare glyphs, no disc and no ring. A filled circle is a card, and a card here covers
            // the photo the screen is built around; the icons only need the scrim underneath them.
            onSurprise?.let { surprise ->
                HeroGlyph(
                    icon = R.drawable.shuffle,
                    description = "Surprise me",
                    onClick = surprise,
                )
                HeroGlyphDivider()
            }
            HeroGlyph(
                icon = R.drawable.palette,
                description = "Customize",
                onClick = onCustomize,
                accented = true,
            )
        }

            if (tipVisible) {
                PersonalizeTip(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 6.dp),
                    onClick = {
                        tipVisible = false
                        onTipSeen(true)
                        onCustomize()
                    },
                )
            }
        }

        // A small micro-label for the time of day, then the listener's own name directly under
        // it. The name is the line that should be read first, so the greeting gets out of its way.
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    draftName = accountName
                    showNameDialog = true
                }
                .padding(vertical = 2.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(1.dp)
                        .background(HaloRoseGold.copy(alpha = 0.85f))
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = greeting.uppercase(),
                    color = onHeroMuted,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 2.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (name.isEmpty()) "Add your name" else name,
                color = if (name.isEmpty()) onHeroMuted else onHero,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 27.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.4).sp,
                    // A soft shadow instead of a plate behind the text: it keeps the name legible
                    // on a bright photo without painting a box over the image.
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 16f,
                    ),
                ),
            )
        }
    }
}

/** One short hint under the palette, on the first launch only. */
@Composable
private fun PersonalizeTip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "Personalize your app here",
        color = Color.White,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier
            .widthIn(max = 220.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.62f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
    )
}

/**
 * One action on the photograph. No disc, no ring, no panel: the icon carries a soft dark halo so it
 * survives a bright sky, and the accent dot under the palette is the only colour on the row.
 */
@Composable
private fun HeroGlyph(
    @DrawableRes icon: Int,
    description: String,
    onClick: () -> Unit,
    accented: Boolean = false,
) {
    Column(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier
                .size(20.dp)
                // A soft dark halo, painted once, instead of a disc behind the glyph: it holds the
                // icon against a bright sky without covering the photograph.
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.30f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = size.minDimension * 1.15f,
                        ),
                        radius = size.minDimension * 1.15f,
                        center = center,
                    )
                },
        )
        if (accented) {
            Spacer(Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .size(2.5.dp)
                    .clip(CircleShape)
                    .background(HaloRoseGold)
            )
        }
    }
}

@Composable
private fun HeroGlyphDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(14.dp)
            .background(Color.White.copy(alpha = 0.22f))
    )
}

/**
 * The top-of-screen lockup used above the feed: the HALO wordmark with a short rose-gold rule under
 * it. It replaces the stock screen name, so the top of Home reads as the brand rather than as an
 * app bar floating over the photograph.
 *
 * The wordmark keeps the signature the old top-left wordmark carried: a long press opens the maker
 * credit. A long press, not a tap, so the label stays a label and the egg is there for anyone who
 * looks for it.
 */
@Composable
fun HaloHomeLockup() {
    var showCredit by remember { mutableStateOf(false) }

    if (showCredit) {
        AlertDialog(
            onDismissRequest = { showCredit = false },
            title = {
                Text(
                    text = "HALO",
                    fontWeight = FontWeight.Light,
                    letterSpacing = 6.sp,
                )
            },
            text = {
                Column {
                    Text(
                        text = "MADE BY",
                        color = HaloRoseGold.copy(alpha = 0.75f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 3.2.sp,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "VISHRANTH",
                        color = HaloRoseGold,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 3.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Personalize your music. Ad free.",
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showCredit = false }) { Text("Close") }
            },
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { showCredit = true })
            },
    ) {
        Text(
            text = "HALO",
            color = Color.White,
            fontSize = 15.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 5.sp,
            // Tracking leaves a gap after the last letter, so the word sits left of centre by
            // half of it; the offset puts it back.
            modifier = Modifier.offset(x = 2.5.dp),
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(22.dp)
                .height(1.5.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            HaloRoseGold,
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

/** The hour of the day on the device clock, read as of right now. */
private fun currentHour(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

/**
 * The words for an hour. The windows follow how an evening is actually felt: late night starts at
 * 22:00, so "Good Evening" no longer runs until midnight.
 */
private fun greetingFor(hour: Int): String = when (hour) {
    in 5..11 -> "Good Morning"
    in 12..16 -> "Good Afternoon"
    in 17..21 -> "Good Evening"
    else -> "Good Night"
}

/**
 * The time of day, kept current.
 *
 * The greeting must never be a value read once when the header first composed: the player service
 * keeps this process alive for days, so a single read could sit on "Good Evening" until the app
 * was force-stopped. It is now derived from a state that is refreshed against the wall clock — on
 * every return to the screen and on a short tick while Home is composed — so the label cannot go
 * stale even if a lifecycle callback is missed.
 */
@Composable
private fun rememberGreeting(): String {
    val lifecycleOwner = LocalLifecycleOwner.current
    val hour by produceState(initialValue = currentHour(), lifecycleOwner) {
        value = currentHour()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> value = currentHour()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        try {
            while (true) {
                // A clock read is free; only a change of hour writes state, so this never
                // recomposes the header on its own.
                value = currentHour()
                delay(20_000L)
            }
        } finally {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return greetingFor(hour)
}
