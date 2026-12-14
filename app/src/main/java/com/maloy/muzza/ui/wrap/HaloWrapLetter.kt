package com.maloy.muzza.ui.wrap

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The introduction: a short letter, read from the top.
 *
 * It is deliberately not centred. A letter starts at the first line and leaves its air at the
 * bottom, next to the signature, instead of floating in the middle of the screen.
 */
@Composable
internal fun WrapLetterPage(
    name: String,
    stats: WrapStats,
    reduceMotion: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = WrapSpace.gutter, vertical = WrapSpace.top),
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("HALO WRAP ${stats.edition}")
        }

        Spacer(Modifier.height(14.dp))

        WrapReveal(reduceMotion, 60) {
            Text(
                text = if (name.isBlank()) "Hey there." else "Hey, $name.",
                style = WrapType.hero,
                color = WrapIvory,
            )
        }

        Spacer(Modifier.height(18.dp))

        WrapReveal(reduceMotion, 120) {
            WrapHairline(Modifier.width(44.dp), color = WrapEmber.copy(alpha = 0.7f))
        }

        Spacer(Modifier.height(24.dp))

        WrapReveal(reduceMotion, 180) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "I made something special for you.",
                    style = WrapType.body,
                    color = WrapIvory,
                )
                Text(
                    text = "Your ${stats.edition} with HALO was filled with music, and I wanted " +
                        "to put together something special to help you look back at it.",
                    style = WrapType.body,
                    color = WrapIvory.copy(alpha = 0.80f),
                )
                Text(
                    text = "Your HALO WRAP is ready. I hope you enjoy reliving those moments.",
                    style = WrapType.body,
                    color = WrapIvory.copy(alpha = 0.80f),
                )
            }
        }

        Spacer(Modifier.height(36.dp))

        WrapReveal(reduceMotion, 260) {
            Column {
                Text(
                    text = "— Vishranth",
                    style = WrapType.value,
                    color = WrapIvory,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "THE DEVELOPER BEHIND HALO",
                    style = WrapType.caption,
                    color = WrapChampagne,
                )
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}
