package com.maloy.muzza.utils

import android.annotation.SuppressLint
import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.SimpleCache
import com.maloy.muzza.constants.MaxImageCacheSizeKey
import com.maloy.muzza.constants.MaxSongCacheSizeKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Keeps the app's caches useful rather than merely big.
 *
 * The downloadable caches are disposable by definition, but they were only ever emptied by hand.
 * Between two visits a stream cache can sit far above the size the listener chose (the evictor
 * only runs on insert, and it is fixed when the cache is created), and one-shot scratch files
 * — exported lyric cards, backup restores — were never removed at all, so "Cache" in Android's
 * app info kept climbing even though "Data" stayed flat.
 *
 * This pass trims to a working set instead of clearing: the artwork Coil already holds and the
 * chunk currently being played are kept, the oldest stream chunks over budget and scratch files
 * nobody can still need are dropped. Nothing here touches downloads, the library or the database.
 */
object CacheMaintenance {

    private const val MIB = 1024L * 1024L
    private const val GIB = 1024L * MIB

    private const val STREAM_CACHE_DIRECTORY = "exoplayer"
    private const val DEFAULT_STREAM_CACHE_MB = 256
    private const val DEFAULT_IMAGE_CACHE_MB = 512

    /** Trim a little past the budget so the next trim is not tomorrow. */
    private const val STREAM_HEADROOM = 0.85

    /** Never remove a chunk touched this recently: it is very likely the one playing. */
    private val RECENTLY_TOUCHED_MS = TimeUnit.MINUTES.toMillis(10)

    /** Exported images and restore copies are only useful for the session that made them. */
    private val SCRATCH_MAX_AGE_MS = TimeUnit.DAYS.toMillis(2)

    suspend fun run(
        context: Context,
        streamCache: SimpleCache? = null,
        downloadCache: SimpleCache? = null,
    ) = withContext(Dispatchers.IO) {
        val prefs = runCatching { context.dataStore.data.first() }.getOrNull() ?: return@withContext

        runCatching { trimStreamCache(context, streamCache, downloadCache, prefs) }
            .onFailure { Timber.w(it, "CacheMaintenance: stream cache trim failed") }
        runCatching { dropImageCacheIfDisabled(context, prefs) }
            .onFailure { Timber.w(it, "CacheMaintenance: image cache cleanup failed") }
        runCatching { trimScratch(context) }
            .onFailure { Timber.w(it, "CacheMaintenance: scratch cleanup failed") }
    }

    /**
     * Enforces the streaming budget from the listener's setting, the free space and the 1 GiB
     * ceiling. Whole cache spans are removed oldest-first, so a short session that is still warm
     * survives and only the cold tail goes.
     */
    private fun trimStreamCache(
        context: Context,
        streamCache: SimpleCache?,
        downloadCache: SimpleCache?,
        prefs: Preferences,
    ) {
        val cache = streamCache ?: return
        val requestedMb = prefs[MaxSongCacheSizeKey] ?: DEFAULT_STREAM_CACHE_MB
        val budget = streamCacheBudget(context, requestedMb)
        if (cache.cacheSpace <= budget) return

        val keepBelow = (budget * STREAM_HEADROOM).toLong()
        val downloads = downloadCache?.keys ?: emptySet()
        val now = System.currentTimeMillis()
        // SimpleCache only exposes spans per key, so the oldest-first order is built across them.
        val spans = ArrayList<CacheSpan>()
        for (key in cache.keys) {
            if (key in downloads) continue
            val keySpans = runCatching { cache.getCachedSpans(key) }.getOrNull() ?: continue
            for (span in keySpans) {
                if (span.isCached) spans += span
            }
        }
        spans.sortBy { span -> span.lastTouchTimestamp }

        var removed = 0
        var reclaimed = 0L
        for (span in spans) {
            if (cache.cacheSpace <= keepBelow) break
            if (now - span.lastTouchTimestamp < RECENTLY_TOUCHED_MS) break
            val length = span.length
            runCatching { cache.removeSpan(span) }
                .onSuccess {
                    removed++
                    if (length > 0) reclaimed += length
                }
        }
        if (removed > 0) {
            Timber.i(
                "CacheMaintenance: stream cache trimmed %d MB across %d spans",
                reclaimed / MIB,
                removed,
            )
        }
    }

    /**
     * The streaming cache is additionally capped at a tenth of the free space and at 1 GiB, so
     * even the "unlimited" option can never grow until the device runs out of room. Mirrors the
     * evictor in `AppModule` so maintenance and creation agree on the same number.
     */
    @SuppressLint("UsableSpace")
    private fun streamCacheBudget(context: Context, requestedMb: Int): Long {
        if (requestedMb == 0) return 0L
        val directory = context.cacheDir.resolve(STREAM_CACHE_DIRECTORY)
        val usable = directory.usableSpace
        val ceiling = minOf(usable / 10, GIB).coerceAtLeast(0L)
        val requested = if (requestedMb < 0) ceiling else requestedMb * MIB
        return requested.coerceIn(0L, ceiling)
    }

    /**
     * When the listener switches image caching off, Coil stops writing — but the directory from
     * before the switch would otherwise sit in the cache forever doing nothing.
     */
    private fun dropImageCacheIfDisabled(context: Context, prefs: Preferences) {
        val requestedMb = prefs[MaxImageCacheSizeKey] ?: DEFAULT_IMAGE_CACHE_MB
        if (requestedMb != 0) return
        val directory = context.cacheDir.resolve("coil")
        if (directory.exists() && directory.deleteRecursively()) {
            Timber.i("CacheMaintenance: removed the disabled image cache")
        }
    }

    /**
     * One-shot files: shared lyric images are written into `cache/images` and backup restores into
     * `cache/restore_*.db`. Both are dead the moment they leave the share sheet, so anything older
     * than the grace period is removed. Playback state, downloads and preferences are untouched.
     */
    private fun trimScratch(context: Context) {
        val cacheDir = context.cacheDir
        val cutoff = System.currentTimeMillis() - SCRATCH_MAX_AGE_MS
        var reclaimed = 0L

        File(cacheDir, "images").listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            if (file.lastModified() >= cutoff) return@forEach
            val length = file.length()
            if (file.delete()) reclaimed += length
        }

        cacheDir.listFiles()?.forEach { file ->
            if (!file.isFile || !file.name.startsWith("restore_")) return@forEach
            if (file.lastModified() >= cutoff) return@forEach
            val length = file.length()
            if (file.delete()) reclaimed += length
        }

        if (reclaimed > 0) {
            Timber.i("CacheMaintenance: reclaimed %d MB of scratch files", reclaimed / MIB)
        }
    }
}
