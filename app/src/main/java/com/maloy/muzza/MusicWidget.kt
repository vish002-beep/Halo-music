package com.maloy.muzza

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import androidx.media3.common.Player
import coil.ImageLoader
import coil.request.ImageRequest
import com.maloy.muzza.constants.HaloExtra
import com.maloy.muzza.playback.PlayerConnection
import com.maloy.muzza.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class MusicWidget : AppWidgetProvider() {
    private val handler = Handler(Looper.getMainLooper())
    private var runnable: Runnable? = null

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context)
        startProgressUpdater(context)
    }

    override fun onEnabled(context: Context) {
        startProgressUpdater(context)
    }

    override fun onDisabled(context: Context) {
        stopProgressUpdater()
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // These broadcasts are sent with PendingIntent.getBroadcast, which is not an ordered
        // broadcast. Calling abortBroadcast() on one throws, and because this runs on the main
        // thread inside the receiver that exception took the whole app down — tapping a widget
        // button killed the process. Nothing here needs to abort: the action is ours alone.
        try {
            when (intent.action) {
                ACTION_PLAY_PAUSE -> PlayerConnection.instance?.togglePlayPause()
                ACTION_PREV -> PlayerConnection.instance?.seekToPrevious()
                ACTION_NEXT -> PlayerConnection.instance?.seekToNext()
                ACTION_SHUFFLE -> PlayerConnection.instance?.toggleShuffle()
                ACTION_LIKE -> PlayerConnection.instance?.toggleLike()
                ACTION_REPLAY -> PlayerConnection.instance?.toggleReplayMode()
                ACTION_STATE_CHANGED, ACTION_UPDATE_PROGRESS -> Unit
                else -> return
            }
        } catch (e: Exception) {
            // A widget button must never be able to crash playback or the app.
            e.printStackTrace()
        }
        updateAllWidgets(context)
    }

    private fun startProgressUpdater(context: Context) {
        stopProgressUpdater()
        val ticker = object : Runnable {
            override fun run() {
                updateAllWidgets(context)
                handler.postDelayed(this, 1000)
            }
        }
        runnable = ticker
        handler.post(ticker)
    }

    private fun stopProgressUpdater() {
        runnable?.let { handler.removeCallbacks(it) }
        runnable = null
    }

    companion object {
        const val ACTION_PLAY_PAUSE = "com.maloy.muzza.ACTION_PLAY_PAUSE"
        const val ACTION_PREV = "com.maloy.muzza.ACTION_PREV"
        const val ACTION_NEXT = "com.maloy.muzza.ACTION_NEXT"
        const val ACTION_SHUFFLE = "com.maloy.muzza.ACTION_SHUFFLE"
        const val ACTION_LIKE = "com.maloy.muzza.ACTION_LIKE"
        const val ACTION_REPLAY = "com.maloy.muzza.ACTION_REPLAY"
        const val ACTION_STATE_CHANGED = "com.maloy.muzza.ACTION_STATE_CHANGED"
        const val ACTION_UPDATE_PROGRESS = "com.maloy.muzza.ACTION_UPDATE_PROGRESS"

        /**
         * Widgets are rebuilt off the main thread: the style lives in DataStore, which is a
         * suspending read, and the progress ticker runs once a second. Blocking the main thread for
         * a colour would be worse than the colour is worth.
         */
        private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        fun updateAllWidgets(context: Context) {
            // One scope for the widget's lifetime. Creating a scope per tick, once a second, left
            // a trail of scopes and jobs that nothing owned, which is exactly the kind of leak
            // that makes the process feel unstable after a while.
            widgetScope.launch {
                // A failure while building a widget must not reach the process's uncaught
                // handler: a moved or removed widget would otherwise close the app.
                try {
                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    val widgetIds = appWidgetManager.getAppWidgetIds(
                        ComponentName(context, MusicWidget::class.java)
                    )
                    val style = readStyle(context)
                    widgetIds.forEach { updateWidget(context, appWidgetManager, it, style) }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }

        private data class WidgetStyle(
            val background: Int,
            val accent: Int,
            val ink: Int,
            val minimal: Boolean,
            val showProgress: Boolean,
        )

        private suspend fun readStyle(context: Context): WidgetStyle {
            val prefs = context.dataStore.data.first()
            val background = when (prefs[HaloExtra.WidgetBackgroundKey] ?: "dark") {
                "light" -> 0xFFF6F2EB.toInt()
                "rose" -> 0xFF231318.toInt()
                "transparent" -> 0x00000000
                // The dark default is the app's own near-black glass, not a flat grey.
                else -> 0xFF101116.toInt()
            }
            val lightBackground = prefs[HaloExtra.WidgetBackgroundKey] == "light"
            // Off-white is the app's default accent, so it is the widget's too. The rest of the
            // palette is kept for anyone who chose one of the older colours.
            val accent = when (prefs[HaloExtra.WidgetAccentKey] ?: "white") {
                "rose" -> 0xFFE8B4B8.toInt()
                "gold" -> 0xFFD8B26A.toInt()
                "mint" -> 0xFF9BD4C1.toInt()
                "sky" -> 0xFF9EC5E8.toInt()
                else -> 0xFFEFE9DE.toInt()
            }
            return WidgetStyle(
                background = background,
                accent = accent,
                ink = if (lightBackground) 0xFF1A1416.toInt() else 0xFFF4EFE9.toInt(),
                minimal = prefs[HaloExtra.WidgetMinimalKey] ?: false,
                showProgress = prefs[HaloExtra.WidgetProgressKey] ?: true,
            )
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            style: WidgetStyle,
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_music)
            val playerConnection = PlayerConnection.instance
            val player = playerConnection?.player

            views.setInt(R.id.widget_root, "setBackgroundColor", style.background)
            // One hairline over the controls, in the widget's accent at a quarter strength: the
            // same rule the sheets and the list rows draw, so the widget reads as part of the app
            // rather than as a stack of buttons.
            views.setInt(
                R.id.widget_hairline,
                "setBackgroundColor",
                (style.accent and 0x00FFFFFF) or 0x33000000,
            )
            listOf(
                R.id.widget_shuffle,
                R.id.widget_prev,
                R.id.widget_play_pause,
                R.id.widget_next,
                R.id.widget_like,
            ).forEach { id ->
                views.setInt(id, "setBackgroundColor", style.background)
                views.setInt(id, "setColorFilter", style.ink)
            }
            listOf(
                R.id.widget_track_title,
                R.id.widget_artist,
                R.id.widget_current_time,
                R.id.widget_total_time,
            ).forEach { id ->
                views.setTextColor(id, style.ink)
            }
            views.setInt(R.id.widget_like, "setColorFilter", style.accent)
            // No progress tint here: setProgressTint(int) is not a remotable method, so the
            // RemoteViews action failed in the launcher, and setProgressTintList only exists from
            // API 31 while this app supports 24. The bar keeps its theme tint instead.

            player?.let { it ->
                views.setTextViewText(R.id.widget_track_title, it.mediaMetadata.title)
                views.setTextViewText(R.id.widget_artist, it.mediaMetadata.artist)
                val playPauseIcon = if (it.playWhenReady) R.drawable.pause else R.drawable.play
                views.setImageViewResource(R.id.widget_play_pause, playPauseIcon)
                val shuffleIcon = if (it.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle
                views.setImageViewResource(R.id.widget_shuffle, shuffleIcon)
                views.setImageViewResource(R.id.widget_like, R.drawable.favorite)
                if (it.repeatMode == Player.REPEAT_MODE_ONE) {
                    views.setInt(R.id.widget_play_pause, "setColorFilter", style.accent)
                } else {
                    views.setInt(R.id.widget_play_pause, "setColorFilter", style.ink)
                }
                val currentPos = formatTime(it.currentPosition)
                val duration = formatTime(it.duration)
                views.setTextViewText(R.id.widget_current_time, currentPos)
                views.setTextViewText(R.id.widget_total_time, duration)
                val progress = if (it.duration > 0) {
                    (it.currentPosition * 100 / it.duration).toInt()
                } else 0
                views.setProgressBar(R.id.widget_progress, 100, progress, false)
                val thumbnailUrl = it.mediaMetadata.artworkUri?.toString()
                if (!thumbnailUrl.isNullOrEmpty()) {
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val request = ImageRequest.Builder(context)
                                .data(thumbnailUrl)
                                .build()
                            val drawable = ImageLoader(context).execute(request).drawable
                            drawable?.let {
                                views.setImageViewBitmap(R.id.widget_album_art, it.toBitmap())
                                appWidgetManager.updateAppWidget(appWidgetId, views)
                            }
                        } catch (e: Exception) {
                            views.setImageViewResource(R.id.widget_album_art, R.drawable.music_note)
                            appWidgetManager.updateAppWidget(appWidgetId, views)
                        }
                    }
                } else {
                    views.setImageViewResource(R.id.widget_album_art, R.drawable.music_note)
                }
            }

            val hidden = if (style.minimal) View.GONE else View.VISIBLE
            views.setViewVisibility(R.id.widget_shuffle, hidden)
            views.setViewVisibility(R.id.widget_like, hidden)
            views.setViewVisibility(R.id.widget_hairline, hidden)

            if (style.showProgress) {
                views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
                views.setViewVisibility(R.id.widget_current_time, View.VISIBLE)
                views.setViewVisibility(R.id.widget_total_time, View.VISIBLE)
            } else {
                views.setViewVisibility(R.id.widget_progress, View.GONE)
                views.setViewVisibility(R.id.widget_current_time, View.GONE)
                views.setViewVisibility(R.id.widget_total_time, View.GONE)
            }

            views.setOnClickPendingIntent(R.id.widget_play_pause, getBroadcastPendingIntent(context, ACTION_PLAY_PAUSE))
            views.setOnClickPendingIntent(R.id.widget_prev, getBroadcastPendingIntent(context, ACTION_PREV))
            views.setOnClickPendingIntent(R.id.widget_next, getBroadcastPendingIntent(context, ACTION_NEXT))
            views.setOnClickPendingIntent(R.id.widget_shuffle, getBroadcastPendingIntent(context, ACTION_SHUFFLE))
            views.setOnClickPendingIntent(R.id.widget_like, getBroadcastPendingIntent(context, ACTION_LIKE))

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun getBroadcastPendingIntent(context: Context, action: String): PendingIntent {
            val intent = Intent(context, MusicWidget::class.java).apply {
                this.action = action
                flags = Intent.FLAG_RECEIVER_FOREGROUND
            }
            return PendingIntent.getBroadcast(
                context,
                action.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        @SuppressLint("DefaultLocale")
        private fun formatTime(millis: Long): String {
            return if (millis < 0) "0:00" else String.format(
                "%d:%02d",
                TimeUnit.MILLISECONDS.toMinutes(millis),
                TimeUnit.MILLISECONDS.toSeconds(millis) -
                        TimeUnit.MINUTES.toSeconds(TimeUnit.MILLISECONDS.toMinutes(millis))
            )
        }
    }
}
