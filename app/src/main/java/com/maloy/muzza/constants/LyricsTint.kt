package com.maloy.muzza.constants

import androidx.compose.ui.graphics.Color

/**
 * The colours the lyric sheet can be painted in.
 *
 * White is the default because that is what the lyrics have always looked like on the player, and
 * the rest of the palette is there for listeners who want the sheet to match the artwork or the
 * preset instead of the theme. [THEME] is the only entry without a fixed colour: it follows the
 * accent the rest of the app is using.
 */
enum class LyricsTint(val label: String, val argb: Long) {
    WHITE("White", 0xFFFFFFFF),
    IVORY("Ivory", 0xFFFFF4DC),
    SKY("Sky", 0xFFA9DDFF),
    MINT("Mint", 0xFFA9F0D1),
    AMBER("Amber", 0xFFFFD48C),
    ROSE("Rose", 0xFFFFB4C8),
    VIOLET("Violet", 0xFFCBB8FF),
    THEME("Accent", 0L);

    /** Null means "ask the theme for its accent colour at draw time". */
    val color: Color? get() = if (this == THEME) null else Color(argb)
}
