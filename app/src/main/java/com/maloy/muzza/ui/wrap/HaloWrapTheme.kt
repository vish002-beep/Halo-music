package com.maloy.muzza.ui.wrap

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.util.Locale
import kotlinx.coroutines.delay

/*
 * Midnight Ember, the HALO WRAP design language.
 *
 * The palette is deliberately small: a dark base, warm ivory for reading, and two warm accents.
 * Ember marks the one thing on a page that matters. Champagne is for quiet labels. Nothing else
 * is coloured, which is why the artwork can be the brightest thing on the screen.
 */

val WrapMidnight = Color(0xFF100D0D)
val WrapEspresso = Color(0xFF29201D)
val WrapEmber = Color(0xFFD49A7D)
val WrapIvory = Color(0xFFF2E8D9)
val WrapChampagne = Color(0xFFA98B69)

/** One spacing scale, so margins match across every card. */
object WrapSpace {
    val gutter = 28.dp
    val top = 8.dp
    val block = 26.dp
    val line = 12.dp
}

/**
 * Two type voices only: a serif for anything the listener should feel, and the system sans for
 * labels and numbers that sit beside it. No bundled font file is needed.
 */
object WrapType {
    val hero = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 36.sp,
        lineHeight = 43.sp,
        letterSpacing = (-0.4).sp,
        fontWeight = FontWeight.Normal,
    )
    val display = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 26.sp,
        lineHeight = 33.sp,
        letterSpacing = (-0.1).sp,
        fontWeight = FontWeight.Normal,
    )
    val numeral = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 62.sp,
        lineHeight = 64.sp,
        letterSpacing = (-1.6).sp,
        fontWeight = FontWeight.Normal,
    )
    val value = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.Normal,
    )
    val body = TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = 16.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.1.sp,
    )
    val label = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp,
    )
    val caption = TextStyle(
        fontSize = 11.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.4.sp,
    )
    val kicker = TextStyle(
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 2.4.sp,
        fontWeight = FontWeight.Medium,
    )
}

/** The artwork tint of the current recap, or null while it is not known yet. */
val LocalWrapTint = staticCompositionLocalOf<Color?> { null }

/**
 * The system "remove animations" setting. Decorative motion stops; the story still works.
 */
@Composable
fun rememberWrapReduceMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
            ) == 0f
        }.getOrDefault(false)
    }
}

@Composable
internal fun WrapKicker(text: String, color: Color = WrapChampagne) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        style = WrapType.kicker,
        color = color,
    )
}

/** A one-pixel rule. Used instead of borders or cards to separate blocks. */
@Composable
internal fun WrapHairline(
    modifier: Modifier = Modifier,
    color: Color = WrapIvory.copy(alpha = 0.13f),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(color)
    )
}

/**
 * Fades one block of a card in, once. A short rise gives the page an arrival without motion that
 * keeps running, and reduced motion removes both.
 */
@Composable
internal fun WrapReveal(
    reduceMotion: Boolean,
    delayMillis: Int = 0,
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
            durationMillis = if (reduceMotion) 0 else 400,
            easing = FastOutSlowInEasing,
        ),
        label = "wrap-reveal",
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = fraction
                translationY = (1f - fraction) * 18f
            }
    ) {
        content()
    }
}

/**
 * A real cover, drawn with a quiet placeholder when the image is missing. Coil keeps the bitmaps
 * in its memory cache, so scrolling back never decodes the same cover twice.
 */
@Composable
internal fun WrapArtwork(
    url: String?,
    modifier: Modifier = Modifier,
    corners: Dp = 4.dp,
    shadow: Dp = 0.dp,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val shape = RoundedCornerShape(corners)
    Box(
        modifier = modifier
            .then(if (shadow > 0.dp) Modifier.shadow(shadow, shape) else Modifier)
            .clip(shape)
            .background(WrapEspresso),
        contentAlignment = Alignment.Center,
    ) {
        if (url.isNullOrBlank()) {
            Text(
                text = "HALO",
                style = WrapType.kicker,
                color = WrapChampagne.copy(alpha = 0.45f),
            )
        } else {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

internal fun wrapMonthName(month: Int): String = when (month) {
    1 -> "January"
    2 -> "February"
    3 -> "March"
    4 -> "April"
    5 -> "May"
    6 -> "June"
    7 -> "July"
    8 -> "August"
    9 -> "September"
    10 -> "October"
    11 -> "November"
    else -> "December"
}

internal fun wrapNumber(value: Int): String =
    String.format(Locale.getDefault(), "%,d", value)

internal fun wrapNumber(value: Long): String =
    String.format(Locale.getDefault(), "%,d", value)

internal fun wrapPlural(value: Int, one: String, many: String): String =
    if (value == 1) "1 $one" else "${wrapNumber(value)} $many"
