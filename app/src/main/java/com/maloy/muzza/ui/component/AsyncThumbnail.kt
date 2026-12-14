package com.maloy.muzza.ui.component

import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.maloy.muzza.utils.coverMemoryCacheKey


@Composable
fun AsyncThumbnail(
    isLocalImageThumbnail: Boolean = true,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    contentDescription: String? = null,
    // A full-screen backdrop that is blurred past recognition does not need a full-resolution
    // bitmap: decoding a small one and blurring that is visually identical and far cheaper per
    // frame, which is what keeps the player smooth while it animates.
    downscaleForBlur: Boolean = false,
    // The player cover turns this off: a crossfade starts from nothing, so during a swipe it looks
    // like the artwork disappeared before it appeared again.
    crossfade: Boolean = true,
    // Decoded size and a matching cache key, so a prefetched cover is found instead of re-decoded
    // while the player is mid-animation. Leave null for ordinary list thumbnails.
    decodeSizePx: Int? = null,
) {
    // No artwork is drawn as a marked placeholder rather than an empty surface: an item that has
    // no thumbnail should never look like one that is still loading, which is what made a swipe
    // end on a blank square.
    if (thumbnailUrl.isNullOrEmpty()) {
        Icon(
            Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = modifier
                .background(MaterialTheme.colorScheme.surfaceColorAtElevation(16.dp))
        )
    } else {
        val context = LocalContext.current
        // Its own cache key: a small version stored under the plain URL would be handed to the
        // full-size cover later and show up blurry.
        val model: Any? = when {
            downscaleForBlur && !thumbnailUrl.isNullOrEmpty() -> remember(context, thumbnailUrl) {
                ImageRequest.Builder(context)
                    .data(thumbnailUrl)
                    .size(320)
                    .memoryCacheKey("halo-backdrop-$thumbnailUrl")
                    .crossfade(false)
                    .build()
            }

            decodeSizePx != null && !thumbnailUrl.isNullOrEmpty() ->
                remember(context, thumbnailUrl, decodeSizePx) {
                    ImageRequest.Builder(context)
                        .data(thumbnailUrl)
                        .size(decodeSizePx)
                        .memoryCacheKey(coverMemoryCacheKey(thumbnailUrl))
                        .crossfade(false)
                        .build()
                }

            !crossfade && !thumbnailUrl.isNullOrEmpty() ->
                remember(context, thumbnailUrl) {
                    ImageRequest.Builder(context)
                        .data(thumbnailUrl)
                        .crossfade(false)
                        .build()
                }

            else -> thumbnailUrl
        }
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}
