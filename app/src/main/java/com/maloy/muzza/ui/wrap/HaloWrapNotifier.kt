package com.maloy.muzza.ui.wrap

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.maloy.muzza.MainActivity
import com.maloy.muzza.R

/**
 * The one notification HALO WRAP sends: "your recap is ready".
 *
 * The notification carries the edition, so the tap can open that exact recap. It uses the same
 * activity as a normal launch: no second screen, no second task.
 */
object HaloWrapNotifier {
    const val CHANNEL_ID = "halo_wrap"
    const val EXTRA_EDITION = "halo_wrap_edition"
    private const val SCHEME = "halo"

    /** The intent the notification opens. Also what an external link looks like. */
    fun intent(context: Context, edition: Int): Intent =
        Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_VIEW
            data = "$SCHEME://wrap/$edition".toUri()
            putExtra(EXTRA_EDITION, edition)
        }

    /**
     * Reads the edition from a launch or a later intent. Both the extra and the link are
     * accepted, so a test tap and a real link behave the same way.
     */
    fun editionFrom(intent: Intent?): Int? {
        if (intent == null) return null

        val fromExtra = intent.getIntExtra(EXTRA_EDITION, 0)
        if (fromExtra > 0) return fromExtra

        val uri = intent.data ?: return null
        if (!SCHEME.equals(uri.scheme, ignoreCase = true)) return null
        if (!"wrap".equals(uri.host, ignoreCase = true)) return null
        return uri.lastPathSegment?.toIntOrNull()?.takeIf { it > 0 }
    }

    /** True when the app is allowed to post. Android 12 and older always allow. */
    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED

    /**
     * Posts the notification. Returns false when the listener did not allow notifications, so the
     * caller can say why nothing happened instead of failing silently.
     */
    fun show(context: Context, edition: Int): Boolean {
        if (!canPost(context)) return false
        ensureChannel(context)

        val pendingIntent = PendingIntent.getActivity(
            context,
            edition,
            intent(context, edition),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val body = "Your songs, your artists, your year. Open HALO WRAP $edition."
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.notification_on)
            .setContentTitle("Your HALO WRAP $edition is ready")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(edition, notification)
            true
        }.getOrDefault(false)
    }

    /** A quiet, one-purpose channel: one message a year. */
    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                "HALO WRAP",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "One message when your yearly recap is ready."
            }
        )
    }
}
