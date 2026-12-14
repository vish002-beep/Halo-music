package com.maloy.muzza.ui.wrap

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.maloy.muzza.LocalPlayerAwareWindowInsets
import com.maloy.muzza.R
import com.maloy.muzza.ui.component.IconButton
import com.maloy.muzza.ui.component.PreferenceEntry
import com.maloy.muzza.ui.component.PreferenceGroupTitle
import com.maloy.muzza.ui.halo.HaloTopAppBar
import com.maloy.muzza.ui.utils.backToMain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The recaps the listener already finished, kept as they were.
 *
 * Each row opens the frozen copy, not a fresh build from the database. That is the whole point:
 * the numbers never move after the year was celebrated.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HaloWrapArchiveScreen(
    navController: NavController,
    scrollBehavior: TopAppBarScrollBehavior,
) {
    val context = LocalContext.current
    val recaps by produceState(initialValue = emptyList<WrapStats>(), context) {
        value = withContext(Dispatchers.IO) { HaloWrapSnapshots.loadAll(context) }
    }

    Column(
        Modifier
            .windowInsetsPadding(LocalPlayerAwareWindowInsets.current)
            .verticalScroll(rememberScrollState())
    ) {
        PreferenceGroupTitle(title = "Your recaps")

        if (recaps.isEmpty()) {
            Text(
                text = "No recap is kept yet. When a year ends and you read its recap to the " +
                    "last card, it is kept here exactly as it was.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 30.dp, vertical = 16.dp),
            )
        }

        recaps.forEach { stats ->
            PreferenceEntry(
                title = { Text("HALO WRAP ${stats.edition}") },
                description = summaryOf(stats),
                icon = { Icon(painterResource(R.drawable.trending_up), null) },
                onClick = { navController.navigate("halo_wrap/edition/${stats.edition}") },
            )
        }
    }

    HaloTopAppBar(
        title = { Text("Your recaps") },
        navigationIcon = {
            IconButton(
                onClick = navController::navigateUp,
                onLongClick = navController::backToMain,
            ) {
                Icon(painterResource(R.drawable.arrow_back), contentDescription = null)
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

/** One line that says what the year held, without opening it. */
private fun summaryOf(stats: WrapStats): String {
    val hours = stats.totalPlayTimeMs / 3_600_000
    val top = stats.topSong?.title
    return buildString {
        append("$hours hours")
        append(" · ")
        append("${stats.totalPlays} plays")
        if (!top.isNullOrBlank()) {
            append(" · ")
            append("Top song: $top")
        }
    }
}
