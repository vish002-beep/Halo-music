package com.maloy.muzza.utils

import android.content.Context
import com.maloy.muzza.db.InternalDatabase
import com.maloy.muzza.db.MusicDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File

/**
 * Keeps HALO's storage footprint from growing without a ceiling.
 *
 * Two things used to grow indefinitely:
 *
 *  1. The streaming cache was created in `filesDir/exoplayer`. Android reports `filesDir` as
 *     "App Data", so "Clear cache" never reclaimed it and the OS never trimmed it. Combined with
 *     a default cap of 1 GB (and an unbounded `NoOpCacheEvictor` for the "unlimited" option),
 *     a day of streaming could silently eat hundreds of megabytes.
 *  2. `song.db` accumulated metadata rows for every song that was ever played or recommended:
 *     [com.maloy.muzza.playback.MusicService.recoverSong] inserts every related song together
 *     with a `related_song_map` row, and never removes them again.
 *
 * This helper fixes up existing installs. New installs never create the legacy directory.
 */
object StorageMaintenance {

    /** Old location of the streaming cache, relative to `filesDir`. */
    private const val LEGACY_STREAM_CACHE_DIRECTORY = "exoplayer"

    /**
     * Only vacuum metadata once the database is actually big. Below this the rewrite costs more
     * than it reclaims, and a normal library is nowhere near this size.
     */
    private const val DATABASE_PRUNE_THRESHOLD_BYTES = 32L * 1024 * 1024

    /**
     * Metadata rows that no longer back anything the listener can see: not in the library, not
     * liked, not downloaded, not cached, not a local file, and not referenced by playback
     * history or any playlist. Foreign keys cascade, so their artist/album/related maps go too.
     */
    private const val PURGE_UNREFERENCED_SONGS = """
        DELETE FROM song
        WHERE inLibrary IS NULL
          AND liked = 0
          AND dateDownload IS NULL
          AND isFromCache = 0
          AND isLocal = 0
          AND id NOT IN (SELECT songId FROM event)
          AND id NOT IN (SELECT songId FROM playlist_song_map)
    """

    /** `format` and `lyrics` are keyed by song id but carry no foreign key, so they need help. */
    private const val PURGE_ORPHANED_FORMATS =
        "DELETE FROM format WHERE id NOT IN (SELECT id FROM song)"
    private const val PURGE_ORPHANED_LYRICS =
        "DELETE FROM lyrics WHERE id NOT IN (SELECT id FROM song)"

    suspend fun run(context: Context, database: MusicDatabase) = withContext(Dispatchers.IO) {
        runCatching { reclaimLegacyStreamCache(context) }
            .onFailure { Timber.w(it, "StorageMaintenance: legacy cache reclaim failed") }
        runCatching { pruneDatabase(context, database) }
            .onFailure { Timber.w(it, "StorageMaintenance: database prune failed") }
    }

    /**
     * The streaming cache now lives in `cacheDir`, so the old `filesDir/exoplayer` tree is dead
     * weight on anyone who already used the app. Delete it once; it is rebuilt on demand.
     */
    private fun reclaimLegacyStreamCache(context: Context) {
        val legacy = File(context.filesDir, LEGACY_STREAM_CACHE_DIRECTORY)
        if (!legacy.exists()) return

        val reclaimedBytes = legacy.walkBottomUp()
            .filter { it.isFile }
            .sumOf { it.length() }

        if (!legacy.deleteRecursively()) {
            Timber.w("StorageMaintenance: could not fully remove %s", legacy.absolutePath)
            return
        }
        Timber.i(
            "StorageMaintenance: reclaimed %d MB of legacy stream cache",
            reclaimedBytes / (1024 * 1024)
        )
    }

    /**
     * Frees pages inside `song.db` rather than shrinking the file: SQLite reuses the freed pages,
     * which is what stops the database from creeping up. A `VACUUM` is deliberately avoided so
     * playback and the library UI are never blocked on a full table rewrite.
     */
    private fun pruneDatabase(context: Context, database: MusicDatabase) {
        val databaseFile = context.getDatabasePath(InternalDatabase.DB_NAME)
        if (databaseFile.length() < DATABASE_PRUNE_THRESHOLD_BYTES) return

        val writable = database.openHelper.writableDatabase
        writable.beginTransaction()
        try {
            writable.execSQL(PURGE_UNREFERENCED_SONGS)
            writable.execSQL(PURGE_ORPHANED_FORMATS)
            writable.execSQL(PURGE_ORPHANED_LYRICS)
            writable.setTransactionSuccessful()
        } finally {
            writable.endTransaction()
        }
        Timber.i("StorageMaintenance: pruned unreferenced metadata from song.db")
    }
}
