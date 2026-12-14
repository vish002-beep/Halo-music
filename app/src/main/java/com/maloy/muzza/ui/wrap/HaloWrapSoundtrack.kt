package com.maloy.muzza.ui.wrap

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.maloy.muzza.LocalPlayerConnection

/*
 * The quiet theme under HALO WRAP.
 *
 * The music is the soundtrack of the flower film that already ships inside the app. It is played
 * from the same `asset:///flower_bloom.mp4`, but on a player of its own with the video track
 * disabled, so only the audio is decoded: nothing is bundled twice and no network is needed.
 *
 * The theme owns its own player, so the listener's queue is never replaced. The listener's music
 * is paused when the story opens and resumed when the story closes.
 *
 * The theme ends with the story: when the wrap leaves the screen the player is released and the
 * volume the listener had is put back. It also pauses when the app goes to the background.
 */

/** The film inside the APK. Its audio track is the wrap's song. */
private const val THEME_ASSET = "asset:///flower_bloom.mp4"

/** Low enough to sit under the story instead of over it. */
private const val THEME_LEVEL = 0.55f

/**
 * The theme state the story reads and controls: whether the song is loaded, and whether the
 * listener muted it. The toggle on the montage page changes [muted] only.
 */
@Stable
internal class WrapSoundtrackState {
    internal var player: Player? = null

    /** True once the theme has loaded and is playing. */
    var available by mutableStateOf(false)
        internal set

    /** True when the listener asked the theme to be quiet. The choice lasts for the story. */
    var muted by mutableStateOf(false)
        private set

    fun toggle() {
        muted = !muted
        val target = player ?: return
        runCatching { target.volume = if (muted) 0f else THEME_LEVEL }
    }
}

/**
 * Builds the theme for one story. It starts when the story opens and ends when the story closes.
 */
@Composable
internal fun rememberWrapSoundtrack(): WrapSoundtrackState {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val connection = LocalPlayerConnection.current
    val appPlayer = connection?.player
    val state = remember { WrapSoundtrackState() }

    DisposableEffect(context, lifecycleOwner) {
        val theme = runCatching {
            ExoPlayer.Builder(context.applicationContext).build()
        }.getOrNull() ?: return@DisposableEffect onDispose { }

        state.player = theme

        runCatching {
            theme.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            // Audio only: the film is drawn by its own layer, so this player must not decode video.
            theme.trackSelectionParameters = theme.trackSelectionParameters
                .buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
            theme.setMediaItem(MediaItem.fromUri(THEME_ASSET))
            theme.repeatMode = Player.REPEAT_MODE_ALL
            theme.volume = if (state.muted) 0f else THEME_LEVEL
            theme.prepare()
            theme.play()
        }

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) state.available = true
            }
        }
        theme.addListener(listener)

        // The story owns the room: the listener's own music waits under it, and comes back after.
        val resumeAppPlayer = runCatching { appPlayer?.isPlaying == true }.getOrDefault(false)
        if (resumeAppPlayer) runCatching { appPlayer?.pause() }

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> runCatching { theme.pause() }
                Lifecycle.Event.ON_RESUME -> runCatching { theme.play() }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            runCatching { theme.pause() }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { theme.removeListener(listener) }
            state.available = false
            state.player = null
            runCatching { theme.release() }
            if (resumeAppPlayer) runCatching { appPlayer?.play() }
        }
    }

    return state
}
