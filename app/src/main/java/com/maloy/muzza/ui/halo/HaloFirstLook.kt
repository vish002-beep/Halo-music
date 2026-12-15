package com.maloy.muzza.ui.halo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maloy.muzza.constants.HaloPreset

/**
 * The one question a new listener gets on the first open: which look to start with. A tap picks
 * the look and closes the dialog; "Not now" keeps the default. It never asks again, and every
 * choice here is also in HALO look.
 */
@Composable
fun HaloFirstLookDialog(
    selected: HaloPreset,
    onPick: (HaloPreset) -> Unit,
    onSkip: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onSkip,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Pick your look",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "You can change this any time in HALO look.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                HaloPreset.entries.forEach { option ->
                    val active = option == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainerLow
                            )
                            .clickable { onPick(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = firstLookLabel(option),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = firstLookLine(option),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (active) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onSkip) {
                Text("Not now")
            }
        },
    )
}

private fun firstLookLabel(preset: HaloPreset): String = when (preset) {
    HaloPreset.GLASS -> "Glass"
    HaloPreset.IMMERSIVE -> "Immersive"
    HaloPreset.AMOLED -> "AMOLED"
    HaloPreset.PREMIUM -> "Premium"
}

private fun firstLookLine(preset: HaloPreset): String = when (preset) {
    HaloPreset.GLASS -> "Frosted and layered, with soft corners"
    HaloPreset.IMMERSIVE -> "The photo is the app, with flat borderless cards"
    HaloPreset.AMOLED -> "True black, dense and light on battery"
    HaloPreset.PREMIUM -> "Warm editorial, with wide margins and hairline rules"
}
