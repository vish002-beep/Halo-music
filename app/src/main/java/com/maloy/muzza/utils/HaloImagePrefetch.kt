package com.maloy.muzza.utils

import android.content.Context
import coil.imageLoader
import coil.request.ImageRequest

/**
 * The player cover's memory cache key. Prefetching and displaying must agree on it, otherwise the
 * warmed bitmap is stored under a key the cover never looks up — which is exactly how a swipe
 * ended on an empty square for a beat.
 */
fun coverMemoryCacheKey(url: String): String = "halo-cover-$url"

/**
 * Puts a cover into Coil's caches before it is needed.
 *
 * The player used to ask for the next cover at the exact moment it slid into view, so the square
 * sat empty while the image was fetched and decoded. Warming the neighbour covers when a track
 * starts means the swipe finds them already in memory, and the same is true for the small
 * thumbnails in lists.
 *
 * [sizePx] is the decode size the cover itself requests. It is shared with the display request on
 * purpose: a prefetch at one size and a display at another produce two bitmaps, and the second one
 * still has to be decoded while the screen is animating.
 */
fun Context.prefetchCover(url: String?, sizePx: Int = DEFAULT_COVER_DECODE_PX) {
    if (url.isNullOrBlank()) return
    runCatching {
        imageLoader.enqueue(
            ImageRequest.Builder(this)
                .data(url)
                .size(sizePx)
                .memoryCacheKey(coverMemoryCacheKey(url))
                .crossfade(false)
                .build()
        )
    }
}

/** Enough pixels for a full-width player cover on a high-density screen, and no more. */
const val DEFAULT_COVER_DECODE_PX = 1024
