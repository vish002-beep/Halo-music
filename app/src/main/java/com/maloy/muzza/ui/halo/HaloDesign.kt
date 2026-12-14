package com.maloy.muzza.ui.halo

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.constants.HaloPreset
import com.maloy.muzza.ui.theme.toColorScheme
import com.maloy.muzza.utils.rememberPreference
import com.materialkolor.hct.Hct
import com.materialkolor.scheme.SchemeTonalSpot

/** HALO's signature accent: warm rose gold, the colour of the wordmark. */
val HaloRoseGold = Color(0xFFD9A184)
val HaloRoseGoldDeep = Color(0xFFA9714F)
val HaloInk = Color(0xFF08080A)

/**
 * The default accent: an off-white, the colour of uncoated paper. It is quiet enough to behave
 * like ink rather than paint — the controls fill with it instead of being decorated in it.
 */
val HaloOffWhite = Color(0xFFEFE9DE)

/**
 * Structural personality of a preset. Colour is handled by [haloColorScheme]; this covers the
 * things that must actually differ so the four presets are not the same layout recoloured:
 * corner treatment, chrome weight, type rhythm and scrim strength.
 */
/** How a preset draws the filter chips that sit on the home photograph. */
enum class HaloChipStyle {
    /** Softly filled pills — the friendly default. */
    SOLID,

    /** Hairline outlines only, so the photo stays uninterrupted. */
    OUTLINE,

    /** Tiny uppercase labels separated by dots, almost no chrome. */
    DOT,

    /** Text with a rule under the selected one — no boxes at all. */
    QUIET,
}

data class HaloStyle(
    val preset: HaloPreset,
    val cardRadius: Dp,
    val heroRadius: Dp,
    val hairlineBorder: Boolean,
    val displayLetterSpacing: TextUnit,
    val displayWeight: FontWeight,
    val bodyLetterSpacing: TextUnit,
    val scrimFloor: Float,
    val showHeroChrome: Boolean,
    val sectionGap: Dp,
    /** Share of the first screen the home photograph owns. */
    val heroFraction: Float,
    /** Base dimming of the photograph, before the user's own brightness is added. */
    val heroDarkness: Float,
    val sectionTitleCaps: Boolean,
    val sectionTitleSpacing: TextUnit,
    val sectionTitleWeight: FontWeight,
    /** Width of one cover in the compact recommendation shelf. */
    val shelfCard: Dp,
    /** Page margin used under the hero and around the shelves. */
    val gutter: Dp,
    val chipStyle: HaloChipStyle,
) {
    companion object {
        /**
         * Frosted and layered: generous corners, hairline edges, quiet medium-weight type. The
         * photograph gets a soft landing into the page instead of a hard cut.
         */
        private val Glass = HaloStyle(
            preset = HaloPreset.GLASS,
            cardRadius = 22.dp,
            heroRadius = 26.dp,
            hairlineBorder = true,
            displayLetterSpacing = (-0.3).sp,
            displayWeight = FontWeight.SemiBold,
            bodyLetterSpacing = 0.2.sp,
            scrimFloor = 0.28f,
            showHeroChrome = true,
            sectionGap = 18.dp,
            heroFraction = 0.56f,
            heroDarkness = 0.12f,
            sectionTitleCaps = false,
            sectionTitleSpacing = 0.sp,
            sectionTitleWeight = FontWeight.SemiBold,
            shelfCard = 96.dp,
            gutter = 16.dp,
            chipStyle = HaloChipStyle.SOLID,
        )

        /**
         * The photograph is the interface: most of the first screen, no chrome rings, flat
         * borderless cards, tight bold type, outlined chips that leave the image alone.
         */
        private val Immersive = HaloStyle(
            preset = HaloPreset.IMMERSIVE,
            cardRadius = 12.dp,
            heroRadius = 12.dp,
            hairlineBorder = false,
            displayLetterSpacing = (-1.1).sp,
            displayWeight = FontWeight.Bold,
            bodyLetterSpacing = 0.sp,
            scrimFloor = 0.36f,
            showHeroChrome = false,
            sectionGap = 12.dp,
            heroFraction = 0.74f,
            heroDarkness = 0.08f,
            sectionTitleCaps = false,
            sectionTitleSpacing = (-0.2).sp,
            sectionTitleWeight = FontWeight.Bold,
            shelfCard = 104.dp,
            gutter = 14.dp,
            chipStyle = HaloChipStyle.OUTLINE,
        )

        /**
         * Battery black and dense: true black surfaces, near-square corners, tiny uppercase
         * micro-labels, least spacing, and a smaller photograph so black dominates the screen.
         */
        private val Amoled = HaloStyle(
            preset = HaloPreset.AMOLED,
            cardRadius = 4.dp,
            heroRadius = 6.dp,
            hairlineBorder = false,
            displayLetterSpacing = 0.3.sp,
            displayWeight = FontWeight.Medium,
            bodyLetterSpacing = 0.5.sp,
            scrimFloor = 0.52f,
            showHeroChrome = false,
            sectionGap = 9.dp,
            heroFraction = 0.44f,
            heroDarkness = 0.24f,
            sectionTitleCaps = true,
            sectionTitleSpacing = 1.8.sp,
            sectionTitleWeight = FontWeight.Medium,
            shelfCard = 84.dp,
            gutter = 14.dp,
            chipStyle = HaloChipStyle.DOT,
        )

        /**
         * Editorial and warm: wide margins, hairline rules, generously tracked labels and twice
         * the breathing room between sections.
         */
        private val Premium = HaloStyle(
            preset = HaloPreset.PREMIUM,
            cardRadius = 18.dp,
            heroRadius = 22.dp,
            hairlineBorder = true,
            displayLetterSpacing = 0.6.sp,
            displayWeight = FontWeight.Normal,
            bodyLetterSpacing = 0.45.sp,
            scrimFloor = 0.30f,
            showHeroChrome = true,
            sectionGap = 26.dp,
            heroFraction = 0.62f,
            heroDarkness = 0.16f,
            sectionTitleCaps = true,
            sectionTitleSpacing = 1.2.sp,
            sectionTitleWeight = FontWeight.Normal,
            shelfCard = 98.dp,
            gutter = 20.dp,
            chipStyle = HaloChipStyle.QUIET,
        )

        fun of(preset: HaloPreset): HaloStyle = when (preset) {
            HaloPreset.GLASS -> Glass
            HaloPreset.IMMERSIVE -> Immersive
            HaloPreset.AMOLED -> Amoled
            HaloPreset.PREMIUM -> Premium
        }
    }
}

val LocalHaloStyle = staticCompositionLocalOf { HaloStyle.of(HaloPreset.GLASS) }

val LocalHaloAccent = staticCompositionLocalOf { HaloOffWhite }

/**
 * Builds the Material colour scheme for a preset. Each preset owns a distinct neutral ladder;
 * [seed] only supplies the accent family so adaptive atmosphere never flattens the designs
 * into the same surface stack.
 */
fun haloColorScheme(
    preset: HaloPreset,
    seed: Color,
    dark: Boolean,
    pureBlack: Boolean = false,
): ColorScheme {
    val seedInt = seed.toArgb()
    val contrast = when (preset) {
        HaloPreset.GLASS -> 0.0
        HaloPreset.IMMERSIVE -> 0.4
        HaloPreset.AMOLED -> 0.6
        HaloPreset.PREMIUM -> 0.2
    }
    val tonal = SchemeTonalSpot(Hct.fromInt(seedInt), dark, contrast).toColorScheme()

    val scheme = when (preset) {
        HaloPreset.GLASS -> if (dark) {
            tonal.copy(
                background = Color(0xFF0A0B0F),
                onBackground = Color(0xFFEDEEF2),
                surface = Color(0xFF11131A),
                onSurface = Color(0xFFF2F3F7),
                surfaceVariant = Color(0xFF1B1E27),
                onSurfaceVariant = Color(0xFFC4C7D2),
                surfaceContainerLowest = Color(0xFF06070A),
                surfaceContainerLow = Color(0xFF0F1117),
                surfaceContainer = Color(0xFF141720),
                surfaceContainerHigh = Color(0xFF1A1D27),
                surfaceContainerHighest = Color(0xFF22262F),
                outline = Color(0xFF3A3E4A),
                outlineVariant = Color(0xFF2A2E38),
            )
        } else {
            tonal.copy(
                background = Color(0xFFF5F6FA),
                onBackground = Color(0xFF12141A),
                surface = Color(0xFFFBFBFE),
                onSurface = Color(0xFF12141A),
                surfaceVariant = Color(0xFFE7E9F0),
                onSurfaceVariant = Color(0xFF494C56),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF8F9FC),
                surfaceContainer = Color(0xFFF1F2F7),
                surfaceContainerHigh = Color(0xFFEAECF2),
                surfaceContainerHighest = Color(0xFFE3E5EC),
                outline = Color(0xFFB9BCC7),
                outlineVariant = Color(0xFFD5D7E0),
            )
        }

        HaloPreset.IMMERSIVE -> if (dark) {
            tonal.copy(
                background = Color(0xFF050506),
                onBackground = Color(0xFFF5F5F4),
                surface = Color(0xFF09090A),
                onSurface = Color(0xFFFFFFFF),
                surfaceVariant = Color(0xFF141416),
                onSurfaceVariant = Color(0xFFCFCFCE),
                surfaceContainerLowest = Color(0xFF000000),
                surfaceContainerLow = Color(0xFF08080A),
                surfaceContainer = Color(0xFF0D0D0F),
                surfaceContainerHigh = Color(0xFF141416),
                surfaceContainerHighest = Color(0xFF1B1B1E),
                outline = Color(0xFF3C3C40),
                outlineVariant = Color(0xFF26262A),
            )
        } else {
            tonal.copy(
                background = Color(0xFFF1F1EE),
                onBackground = Color(0xFF0B0B0A),
                surface = Color(0xFFF7F7F4),
                onSurface = Color(0xFF0B0B0A),
                surfaceVariant = Color(0xFFE3E3DE),
                onSurfaceVariant = Color(0xFF3E3E39),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFF4F4F1),
                surfaceContainer = Color(0xFFEDEDE9),
                surfaceContainerHigh = Color(0xFFE6E6E1),
                surfaceContainerHighest = Color(0xFFDFDFDA),
                outline = Color(0xFFB4B4AE),
                outlineVariant = Color(0xFFD0D0CA),
            )
        }

        HaloPreset.AMOLED -> if (dark) {
            tonal.copy(
                background = Color.Black,
                onBackground = Color(0xFFF0F0F0),
                surface = Color.Black,
                onSurface = Color(0xFFF4F4F4),
                surfaceVariant = Color(0xFF0B0B0B),
                onSurfaceVariant = Color(0xFFA9A9A9),
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color(0xFF050505),
                surfaceContainer = Color(0xFF0A0A0A),
                surfaceContainerHigh = Color(0xFF101010),
                surfaceContainerHighest = Color(0xFF161616),
                outline = Color(0xFF333333),
                outlineVariant = Color(0xFF1E1E1E),
            )
        } else {
            tonal.copy(
                background = Color(0xFFFCFCFC),
                onBackground = Color(0xFF0A0A0A),
                surface = Color(0xFFFFFFFF),
                onSurface = Color(0xFF0A0A0A),
                surfaceVariant = Color(0xFFF0F0F0),
                onSurfaceVariant = Color(0xFF4A4A4A),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAFAFA),
                surfaceContainer = Color(0xFFF4F4F4),
                surfaceContainerHigh = Color(0xFFEEEEEE),
                surfaceContainerHighest = Color(0xFFE7E7E7),
                outline = Color(0xFFC2C2C2),
                outlineVariant = Color(0xFFDCDCDC),
            )
        }

        HaloPreset.PREMIUM -> if (dark) {
            tonal.copy(
                background = Color(0xFF0B0A09),
                onBackground = Color(0xFFF3EDE7),
                surface = Color(0xFF100E0D),
                onSurface = Color(0xFFF7F2EC),
                surfaceVariant = Color(0xFF191614),
                onSurfaceVariant = Color(0xFFCFC3B8),
                surfaceContainerLowest = Color(0xFF070606),
                surfaceContainerLow = Color(0xFF121010),
                surfaceContainer = Color(0xFF171413),
                surfaceContainerHigh = Color(0xFF1E1A18),
                surfaceContainerHighest = Color(0xFF272220),
                outline = Color(0xFF4A4139),
                outlineVariant = Color(0xFF302A26),
            )
        } else {
            tonal.copy(
                background = Color(0xFFF7F2EC),
                onBackground = Color(0xFF1A1512),
                surface = Color(0xFFFCF9F5),
                onSurface = Color(0xFF1A1512),
                surfaceVariant = Color(0xFFEDE4DA),
                onSurfaceVariant = Color(0xFF574A40),
                surfaceContainerLowest = Color(0xFFFFFFFF),
                surfaceContainerLow = Color(0xFFFAF5F0),
                surfaceContainer = Color(0xFFF3ECE4),
                surfaceContainerHigh = Color(0xFFECE3D9),
                surfaceContainerHighest = Color(0xFFE4DACE),
                outline = Color(0xFFB7A797),
                outlineVariant = Color(0xFFD6C9BB),
            )
        }
    }

    return if (pureBlack && dark && preset != HaloPreset.AMOLED) {
        scheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
        )
    } else if (pureBlack && dark) {
        scheme
    } else {
        scheme
    }
}

fun haloShapes(style: HaloStyle): Shapes = Shapes(
    extraSmall = RoundedCornerShape(style.cardRadius * 0.35f),
    small = RoundedCornerShape(style.cardRadius * 0.55f),
    medium = RoundedCornerShape(style.cardRadius * 0.8f),
    large = RoundedCornerShape(style.cardRadius),
    extraLarge = RoundedCornerShape(style.cardRadius * 1.25f),
)

fun haloTypography(style: HaloStyle): Typography {
    val base = Typography()
    fun TextStyle.track(): TextStyle = copy(letterSpacing = style.bodyLetterSpacing)
    return base.copy(
        displayLarge = base.displayLarge.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        displayMedium = base.displayMedium.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        displaySmall = base.displaySmall.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        headlineLarge = base.headlineLarge.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        headlineMedium = base.headlineMedium.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        headlineSmall = base.headlineSmall.copy(
            letterSpacing = style.displayLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        titleLarge = base.titleLarge.copy(
            letterSpacing = style.bodyLetterSpacing,
            fontWeight = style.displayWeight,
        ),
        titleMedium = base.titleMedium.track(),
        titleSmall = base.titleSmall.track(),
        bodyLarge = base.bodyLarge.track(),
        bodyMedium = base.bodyMedium.track(),
        bodySmall = base.bodySmall.track(),
        labelLarge = base.labelLarge.copy(
            letterSpacing = (style.bodyLetterSpacing.value + 0.2f).sp,
        ),
        labelMedium = base.labelMedium.copy(
            letterSpacing = (style.bodyLetterSpacing.value + 0.3f).sp,
        ),
        labelSmall = base.labelSmall.copy(
            letterSpacing = (style.bodyLetterSpacing.value + 0.4f).sp,
        ),
    )
}

/** Screen-level wash. Presets differ in how much colour is allowed to bleed in. */
@Composable
fun rememberHaloBackdrop(preset: HaloPreset): Brush {
    val scheme = MaterialTheme.colorScheme
    val accent = LocalHaloAccent.current
    return remember(preset, scheme.background, accent) {
        when (preset) {
            HaloPreset.GLASS -> Brush.verticalGradient(
                listOf(
                    scheme.surfaceContainerHigh.copy(alpha = 0.55f),
                    scheme.background,
                    scheme.background,
                )
            )

            HaloPreset.IMMERSIVE -> Brush.verticalGradient(
                listOf(
                    scheme.background,
                    accent.copy(alpha = 0.10f),
                    scheme.background,
                )
            )

            HaloPreset.AMOLED -> Brush.verticalGradient(listOf(scheme.background, scheme.background))

            HaloPreset.PREMIUM -> Brush.verticalGradient(
                listOf(
                    scheme.surfaceContainer.copy(alpha = 0.9f),
                    scheme.background,
                )
            )
        }
    }
}

@Composable
fun HaloTheme(
    preset: HaloPreset,
    accent: Color,
    darkTheme: Boolean,
    pureBlack: Boolean,
    content: @Composable () -> Unit,
) {
    val style = remember(preset) { HaloStyle.of(preset) }
    // Resolved once for the app, so the cards, the shelves, the rows, the bar and the mini player
    // all read the same glass instead of each of them watching the preferences separately.
    val glassSpec = rememberHaloGlassSpec()
    // Resolved once here and handed down through the CompositionLocal, so every button, row and
    // screen asks the same flag. When it is false nothing in ManiacMode.kt is composed at all.
    val (maniacMode) = rememberPreference(HaloExtra.ManiacModeKey, false)
    // Independent switch for the player's parallax depth: it works on its own as well as beside
    // Maniac mode, so it gets its own flag rather than being folded into the other one.
    val (spatialPlayer) = rememberPreference(HaloExtra.SpatialPlayerKey, false)
    val scheme = remember(preset, accent, darkTheme, pureBlack) {
        haloColorScheme(preset, accent, darkTheme, pureBlack)
    }
    val typography = remember(style) { haloTypography(style) }
    val shapes = remember(style) { haloShapes(style) }

    CompositionLocalProvider(
        LocalHaloStyle provides style,
        LocalHaloAccent provides accent,
        LocalHaloGlassSpec provides glassSpec,
        LocalManiacMode provides maniacMode,
        LocalSpatialPlayer provides spatialPlayer,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}
