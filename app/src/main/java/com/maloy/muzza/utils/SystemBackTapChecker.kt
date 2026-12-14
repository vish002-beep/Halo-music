package com.maloy.muzza.utils

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings

/**
 * Looks for a back-tap gesture that the phone itself (a third party or the OEM) already owns.
 *
 * HALO can only listen while its player is on screen, so it hears the same double tap the system
 * hears. Rather than guessing, the settings screen asks this first: a detected conflict gets a
 * warning with a shortcut into system settings, everything else gets the quiet one-line note.
 *
 * Every probe is wrapped on its own: `Settings.Secure` can throw on locked-down OEM builds and
 * the package manager can throw on a package that is installed but hidden.
 */
object SystemBackTapChecker {

    enum class Status {
        /** A system or third-party back-tap is active and will fire alongside HALO. */
        CONFLICT_DETECTED,

        /** Nothing found, or an OEM whose gesture we cannot read: only a gentle hint is shown. */
        OEM_HINT,
    }

    /** Pixel / AOSP Quick Tap. 1 means the gesture is switched on. */
    private const val COLUMBUS_ENABLED = "columbus_enabled"

    /** Known back-tap apps: Samsung Good Lock's RegiStar module and Tap, Tap. */
    private val KNOWN_BACK_TAP_PACKAGES = listOf(
        "com.samsung.android.app.registar",
        "com.kieronquinn.app.taptap",
    )

    fun check(context: Context): Status {
        if (isSystemQuickTapEnabled(context)) return Status.CONFLICT_DETECTED
        if (hasThirdPartyBackTap(context)) return Status.CONFLICT_DETECTED
        return Status.OEM_HINT
    }

    private fun isSystemQuickTapEnabled(context: Context): Boolean = try {
        Settings.Secure.getInt(
            context.contentResolver,
            COLUMBUS_ENABLED,
            0,
        ) == 1
    } catch (_: Throwable) {
        false
    }

    private fun hasThirdPartyBackTap(context: Context): Boolean {
        val packageManager = context.packageManager ?: return false
        return KNOWN_BACK_TAP_PACKAGES.any { packageName ->
            try {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            } catch (_: Throwable) {
                false
            }
        }
    }
}
