package com.maloy.muzza.ui.wrap

import android.content.Context
import java.io.File
import java.time.LocalDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Finished recaps, kept exactly as they were celebrated.
 *
 * The endless `event` table keeps growing, so a recap that is rebuilt later would show different
 * numbers. A finished recap is written once to a small file and read from there afterwards. The
 * file is never rewritten: the first finish wins, which is what "your 2025" should mean.
 *
 * Sample numbers are never frozen. They belong to the preview, not to the listener's year.
 */
object HaloWrapSnapshots {
    private const val FOLDER = "wrap"
    private const val PREFIX = "wrap_"

    fun isFrozen(context: Context, edition: Int): Boolean = file(context, edition).exists()

    /** Editions already frozen, newest first. */
    suspend fun editions(context: Context): List<Int> = withContext(Dispatchers.IO) {
        directory(context)
            .listFiles()
            ?.mapNotNull { it.name.editionOf() }
            ?.sortedDescending()
            .orEmpty()
    }

    /** Every frozen recap, newest first. Small files, so the archive can load them all. */
    suspend fun loadAll(context: Context): List<WrapStats> = withContext(Dispatchers.IO) {
        editions(context).mapNotNull { load(context, it) }
    }

    suspend fun load(context: Context, edition: Int): WrapStats? = withContext(Dispatchers.IO) {
        val file = file(context, edition)
        if (!file.exists()) return@withContext null

        runCatching { fromJson(JSONObject(file.readText())) }.getOrNull()
    }

    /**
     * Freezes this recap. Returns true when a frozen copy exists after the call, including the
     * case where an earlier finish already wrote one.
     */
    suspend fun freeze(context: Context, stats: WrapStats): Boolean =
        withContext(Dispatchers.IO) {
            if (stats.isDemo || stats.isEmpty) return@withContext false

            val file = file(context, stats.edition)
            if (file.exists()) return@withContext true

            runCatching {
                file.parentFile?.mkdirs()
                file.writeText(toJson(stats).toString())
                true
            }.getOrDefault(false)
        }

    private fun directory(context: Context) = File(context.filesDir, FOLDER)

    private fun file(context: Context, edition: Int) =
        File(directory(context), "$PREFIX$edition.json")

    private fun String.editionOf(): Int? =
        takeIf { it.startsWith(PREFIX) && it.endsWith(".json") }
            ?.removePrefix(PREFIX)
            ?.removeSuffix(".json")
            ?.toIntOrNull()

    private fun toJson(stats: WrapStats): JSONObject = JSONObject().apply {
        put("edition", stats.edition)
        put("totalPlayTimeMs", stats.totalPlayTimeMs)
        put("totalPlays", stats.totalPlays)
        put("distinctSongs", stats.distinctSongs)
        put("distinctArtists", stats.distinctArtists)
        put("topArtistName", stats.topArtistName ?: JSONObject.NULL)
        put("topArtistImageUrl", stats.topArtistImageUrl ?: JSONObject.NULL)
        put("topArtistPlays", stats.topArtistPlays)
        put("topAlbumTitle", stats.topAlbumTitle ?: JSONObject.NULL)
        put("topAlbumArtist", stats.topAlbumArtist ?: JSONObject.NULL)
        put("topAlbumImageUrl", stats.topAlbumImageUrl ?: JSONObject.NULL)
        put("topAlbumPlays", stats.topAlbumPlays)
        put("trackingSince", stats.trackingSince?.toString() ?: JSONObject.NULL)
        put("listeningAge", stats.listeningAge ?: JSONObject.NULL)
        put("listeningYear", stats.listeningYear ?: JSONObject.NULL)
        put("topSong", stats.topSong?.let(::songToJson) ?: JSONObject.NULL)

        put("soundtrack", JSONArray().apply {
            stats.soundtrack.forEach { put(songToJson(it)) }
        })
        put("months", JSONArray().apply {
            stats.months.forEach { month ->
                put(JSONObject().apply {
                    put("month", month.month)
                    put("playTimeMs", month.playTimeMs)
                    put("plays", month.plays)
                })
            }
        })
        put("personality", stats.personality?.let { personality ->
            JSONObject().apply {
                put("title", personality.title)
                put("line", personality.line)
            }
        } ?: JSONObject.NULL)
    }

    private fun songToJson(song: WrapSong): JSONObject = JSONObject().apply {
        put("id", song.id)
        put("title", song.title)
        put("artist", song.artist ?: JSONObject.NULL)
        put("artworkUrl", song.artworkUrl ?: JSONObject.NULL)
        put("playTimeMs", song.playTimeMs)
        put("plays", song.plays)
    }

    private fun fromJson(json: JSONObject): WrapStats = WrapStats(
        edition = json.getInt("edition"),
        // A frozen recap is always the listener's own year.
        isDemo = false,
        totalPlayTimeMs = json.getLong("totalPlayTimeMs"),
        totalPlays = json.getInt("totalPlays"),
        distinctSongs = json.getInt("distinctSongs"),
        distinctArtists = json.getInt("distinctArtists"),
        topSong = json.optJSONObject("topSong")?.let(::songFromJson),
        topArtistName = json.stringOrNull("topArtistName"),
        topArtistImageUrl = json.stringOrNull("topArtistImageUrl"),
        topArtistPlays = json.optInt("topArtistPlays"),
        topAlbumTitle = json.stringOrNull("topAlbumTitle"),
        topAlbumArtist = json.stringOrNull("topAlbumArtist"),
        topAlbumImageUrl = json.stringOrNull("topAlbumImageUrl"),
        topAlbumPlays = json.optInt("topAlbumPlays"),
        months = json.optJSONArray("months")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                val month = array.optJSONObject(index) ?: return@mapNotNull null
                WrapMonth(
                    month = month.optInt("month"),
                    playTimeMs = month.optLong("playTimeMs"),
                    plays = month.optInt("plays"),
                )
            }
        }.orEmpty(),
        personality = json.optJSONObject("personality")?.let { personality ->
            WrapPersonality(
                title = personality.optString("title"),
                line = personality.optString("line"),
            )
        },
        soundtrack = json.optJSONArray("soundtrack")?.let { array ->
            (0 until array.length()).mapNotNull { index ->
                array.optJSONObject(index)?.let(::songFromJson)
            }
        }.orEmpty(),
        trackingSince = json.stringOrNull("trackingSince")?.let { value ->
            runCatching { LocalDateTime.parse(value) }.getOrNull()
        },
        listeningAge = if (json.isNull("listeningAge")) null else json.optInt("listeningAge"),
        listeningYear = if (json.isNull("listeningYear")) null else json.optInt("listeningYear"),
    )

    private fun songFromJson(json: JSONObject): WrapSong = WrapSong(
        id = json.optString("id"),
        title = json.optString("title"),
        artist = json.stringOrNull("artist"),
        artworkUrl = json.stringOrNull("artworkUrl"),
        playTimeMs = json.optLong("playTimeMs"),
        plays = json.optInt("plays"),
    )

    private fun JSONObject.stringOrNull(key: String): String? =
        if (isNull(key)) null else optString(key).ifBlank { null }
}
