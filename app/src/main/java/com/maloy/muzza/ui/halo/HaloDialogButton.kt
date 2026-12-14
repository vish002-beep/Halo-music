package com.maloy.muzza.ui.halo

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * The action on a dialog: a tracked, uppercase label with no filled shell.
 *
 * Material's text button is sentence case at 14sp, which is the one place in a dialog the app still
 * spoke Material. HALO labels are uppercase and tracked, so a confirm reads as the accent word and
 * a dismiss reads as a quiet one, and neither draws a box around itself.
 */
@Composable
fun HaloDialogButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    emphasis: Boolean = false,
) {
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.textButtonColors(
            contentColor = if (emphasis) haloAccentOnPage() else MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
        ),
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (emphasis) FontWeight.SemiBold else FontWeight.Medium,
            letterSpacing = 1.3.sp,
        )
    }
}
