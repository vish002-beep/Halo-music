package com.maloy.muzza.ui.wrap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * The journey cards.
 *
 * Each measurement gets its own layout instead of one shared card: a numeral for time, a bleeding
 * cover for the artist, a band for the album, a type-only statement for the personality. The page
 * margin, the hairline and the two type voices are what tie them together.
 */

@Composable
internal fun WrapListeningPage(stats: WrapStats, reduceMotion: Boolean) {
    val hours = stats.totalPlayTimeMs / 3_600_000
    val minutes = ((stats.totalPlayTimeMs % 3_600_000) / 60_000).toInt()
    val showHours = hours > 0
    val heroNumber = if (showHours) wrapNumber(hours) else wrapNumber(minutes)
    val heroUnit = when {
        showHours && hours == 1L -> "hour"
        showHours -> "hours"
        minutes == 1 -> "minute"
        else -> "minutes"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Your year in listening")
        }

        Spacer(Modifier.height(18.dp))

        WrapReveal(reduceMotion, 60) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = heroNumber,
                    style = WrapType.numeral,
                    color = WrapIvory,
                    maxLines = 1,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = heroUnit,
                    style = WrapType.display,
                    color = WrapChampagne,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }

        if (showHours && minutes > 0) {
            WrapReveal(reduceMotion, 100) {
                Text(
                    text = "and ${wrapPlural(minutes, "minute", "minutes")}",
                    style = WrapType.body,
                    color = WrapIvory.copy(alpha = 0.65f),
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        WrapReveal(reduceMotion, 150) {
            Column {
                WrapHairline()
                WrapStatRow("Songs played", wrapNumber(stats.totalPlays))
                WrapHairline()
                WrapStatRow("Different songs", wrapNumber(stats.distinctSongs))
                WrapHairline()
                WrapStatRow("Artists heard", wrapNumber(stats.distinctArtists))
            }
        }

        Spacer(Modifier.weight(1f))

        stats.trackingSince?.let { since ->
            if (since.year == stats.edition && (since.monthValue > 1 || since.dayOfMonth > 1)) {
                WrapReveal(reduceMotion, 220) {
                    Text(
                        text = "HALO started counting your plays on " +
                            "${since.dayOfMonth} ${wrapMonthName(since.monthValue)}. " +
                            "The months before that are not in this recap.",
                        style = WrapType.caption,
                        color = WrapIvory.copy(alpha = 0.40f),
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WrapStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label.uppercase(Locale.getDefault()),
            style = WrapType.kicker,
            color = WrapChampagne.copy(alpha = 0.85f),
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = WrapType.value,
            color = WrapIvory,
        )
    }
}

@Composable
internal fun WrapArtistPage(stats: WrapStats, reduceMotion: Boolean) {
    val name = stats.topArtistName ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            // One small square, on the same left edge as the words. Nothing bleeds off the page.
            WrapArtwork(
                url = stats.topArtistImageUrl,
                modifier = Modifier.size(124.dp),
                corners = 2.dp,
            )
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 120) {
            Column {
                WrapKicker("Artist of the year")
                Spacer(Modifier.height(WrapSpace.line))
                Text(
                    text = name,
                    style = WrapType.hero,
                    color = WrapIvory,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(WrapSpace.line))
                Text(
                    text = "You came back to them ${wrapNumber(stats.topArtistPlays)} times " +
                        "this year.",
                    style = WrapType.body,
                    color = WrapIvory.copy(alpha = 0.75f),
                )
            }
        }
    }
}

@Composable
internal fun WrapSongPage(stats: WrapStats, reduceMotion: Boolean) {
    val song = stats.topSong ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Song of the year")
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 60) {
            WrapArtwork(
                url = song.artworkUrl,
                modifier = Modifier.size(148.dp),
                corners = 2.dp,
            )
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 140) {
            Column {
                Text(
                    text = song.title,
                    style = WrapType.display,
                    color = WrapIvory,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                song.artist?.let { artist ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = artist,
                        style = WrapType.label,
                        color = WrapChampagne,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(18.dp))
                WrapHairline(Modifier.width(40.dp), color = WrapEmber.copy(alpha = 0.6f))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "PLAYED",
                        style = WrapType.kicker,
                        color = WrapChampagne.copy(alpha = 0.85f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = wrapNumber(song.plays),
                        style = WrapType.value,
                        color = WrapIvory,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (song.plays == 1) "TIME" else "TIMES",
                        style = WrapType.kicker,
                        color = WrapChampagne.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
internal fun WrapAlbumPage(stats: WrapStats, reduceMotion: Boolean) {
    val title = stats.topAlbumTitle ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Album of the year")
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 60) {
            WrapArtwork(
                url = stats.topAlbumImageUrl,
                modifier = Modifier.size(148.dp),
                corners = 2.dp,
            )
        }

        Spacer(Modifier.height(WrapSpace.block))

        WrapReveal(reduceMotion, 140) {
            Text(
                text = title,
                style = WrapType.display,
                color = WrapIvory,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }

        stats.topAlbumArtist?.let { artist ->
            Spacer(Modifier.height(6.dp))
            WrapReveal(reduceMotion, 180) {
                Text(
                    text = artist,
                    style = WrapType.label,
                    color = WrapChampagne,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(18.dp))

        WrapReveal(reduceMotion, 220) {
            Text(
                text = "${wrapNumber(stats.topAlbumPlays)} plays from this album.",
                style = WrapType.body,
                color = WrapIvory.copy(alpha = 0.65f),
            )
        }

        Spacer(Modifier.weight(1f))
    }
}

@Composable
internal fun WrapRhythmPage(stats: WrapStats, reduceMotion: Boolean) {
    val peak = stats.months.maxOfOrNull { it.playTimeMs }?.coerceAtLeast(1L) ?: 1L
    val loudest = stats.months.maxByOrNull { it.playTimeMs }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Your listening rhythm")
        }

        Spacer(Modifier.height(16.dp))

        WrapReveal(reduceMotion, 60) {
            Text(
                text = "Some months sounded louder than others.",
                style = WrapType.display,
                color = WrapIvory,
            )
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 120) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                stats.months.forEach { month ->
                    val fraction = (month.playTimeMs.toFloat() / peak).coerceIn(0.02f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .fillMaxHeight(fraction)
                                .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                .background(
                                    if (month.playTimeMs == peak) WrapEmber
                                    else WrapIvory.copy(alpha = 0.16f)
                                )
                        )
                    }
                }
            }
        }

        WrapReveal(reduceMotion, 160) {
            Column {
                WrapHairline()
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    listOf("J", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")
                        .forEach { mark ->
                            Text(
                                text = mark,
                                style = WrapType.caption,
                                fontSize = 9.sp,
                                color = WrapIvory.copy(alpha = 0.32f),
                                modifier = Modifier.weight(1f),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            )
                        }
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        if (loudest != null && loudest.playTimeMs > 0) {
            WrapReveal(reduceMotion, 220) {
                Column {
                    Text(
                        text = "${wrapMonthName(loudest.month)} was your loudest month.",
                        style = WrapType.body,
                        color = WrapIvory,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${wrapNumber(loudest.plays)} plays",
                        style = WrapType.caption,
                        color = WrapChampagne,
                    )
                }
            }
        }
    }
}

@Composable
internal fun WrapPersonalityPage(stats: WrapStats, reduceMotion: Boolean) {
    val personality = stats.personality ?: return

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        Spacer(Modifier.height(24.dp))

        WrapReveal(reduceMotion) {
            WrapKicker("Your listening personality")
        }

        Spacer(Modifier.height(22.dp))

        WrapReveal(reduceMotion, 80) {
            Text(
                text = personality.title,
                style = WrapType.hero,
                color = WrapIvory,
            )
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 140) {
            WrapHairline(Modifier.width(52.dp), color = WrapEmber.copy(alpha = 0.7f))
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 180) {
            Text(
                text = personality.line,
                style = WrapType.body,
                color = WrapIvory.copy(alpha = 0.80f),
            )
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 240) {
            Text(
                text = "FROM THE PLAYS HALO COUNTED IN ${stats.edition}",
                style = WrapType.caption,
                color = WrapChampagne.copy(alpha = 0.60f),
            )
        }
    }
}

@Composable
internal fun WrapSoundtrackPage(stats: WrapStats, reduceMotion: Boolean) {
    // The montage may carry more covers than this page can list comfortably.
    val songs = stats.soundtrack.take(5)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Your ${stats.edition} soundtrack")
        }

        Spacer(Modifier.height(14.dp))

        WrapReveal(reduceMotion, 60) {
            Text(
                text = "The songs that defined your year.",
                style = WrapType.display,
                color = WrapIvory,
            )
        }

        Spacer(Modifier.height(22.dp))

        songs.forEachIndexed { index, song ->
            WrapReveal(reduceMotion, 100 + index * 60) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = (index + 1).toString().padStart(2, '0'),
                            style = WrapType.caption,
                            color = WrapChampagne,
                            modifier = Modifier.width(26.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = song.title,
                                style = WrapType.label,
                                color = WrapIvory,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            song.artist?.let { artist ->
                                Text(
                                    text = artist,
                                    style = WrapType.caption,
                                    color = WrapIvory.copy(alpha = 0.45f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Text(
                            text = wrapNumber(song.plays),
                            style = WrapType.label,
                            color = WrapIvory.copy(alpha = 0.55f),
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    if (index != songs.lastIndex) WrapHairline()
                }
            }
        }

        Spacer(Modifier.weight(1f))
    }
}

/**
 * The listening age.
 *
 * One number, taken from the release year of the songs the year was built on, weighted by how
 * long each one played. It is shown only when at least one of those songs carries a known year,
 * so a thin library never produces a made-up age.
 */
@Composable
internal fun WrapListeningAgePage(stats: WrapStats, reduceMotion: Boolean) {
    val age = stats.listeningAge ?: return
    val year = stats.listeningYear ?: (stats.edition - age)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = WrapSpace.gutter, vertical = 18.dp)
    ) {
        WrapReveal(reduceMotion) {
            WrapKicker("Your listening age")
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 60) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = age.toString(),
                    style = WrapType.numeral,
                    color = WrapIvory,
                    maxLines = 1,
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (age == 1) "year" else "years",
                    style = WrapType.display,
                    color = WrapChampagne,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        WrapReveal(reduceMotion, 120) {
            WrapHairline(Modifier.width(44.dp), color = WrapEmber.copy(alpha = 0.7f))
        }

        Spacer(Modifier.height(18.dp))

        WrapReveal(reduceMotion, 180) {
            Text(
                text = "The music you played most was released around $year.",
                style = WrapType.body,
                color = WrapIvory.copy(alpha = 0.80f),
            )
        }

        Spacer(Modifier.weight(1f))

        WrapReveal(reduceMotion, 240) {
            Text(
                text = "FROM THE RELEASE YEAR OF THE SONGS HALO COUNTED IN ${stats.edition}",
                style = WrapType.caption,
                color = WrapChampagne.copy(alpha = 0.60f),
            )
        }
    }
}
