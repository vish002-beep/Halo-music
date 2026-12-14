package com.maloy.muzza.ui.halo

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes

/**
 * HALO's toast.
 *
 * The system toast is a stock Material pill floating over a page that no longer looks like
 * Material: the corners, the type and the fill all disagree with everything around it. This draws
 * the same message on a HALO plate instead — a near-black glass, a hairline edge, tracked text no
 * larger than a caption — so a confirmation reads as part of the app.
 *
 * It never throws and never blocks. The view is built on the main thread (a toast belongs there
 * anyway), reads are kept off the caller's thread, and if the platform refuses a custom view the
 * message falls back to the ordinary toast rather than being lost. That fallback matters: some
 * launchers and newer Android versions restrict custom toast layouts, and a lost confirmation is
 * worse than an ugly one.
 */
object HaloToast {
    private val main = Handler(Looper.getMainLooper())

    /** Plate colours, kept in the same family as the dark HALO surfaces. */
    private const val PlateFill = 0xF0111117.toInt()
    private const val PlateEdge = 0x33EFE9DE
    private const val PlateInk = 0xFFF4EFE9.toInt()

    fun show(context: Context, text: CharSequence, long: Boolean = false) {
        if (text.isBlank()) return
        val app = context.applicationContext
        val duration = if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT

        val post: () -> Unit = {
            try {
                val density = app.resources.displayMetrics.density
                fun dp(value: Int) = (value * density).toInt()

                val plate = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = dp(14).toFloat()
                    setColor(PlateFill)
                    setStroke(dp(1).coerceAtLeast(1), PlateEdge)
                }

                val label = TextView(app).apply {
                    this.text = text
                    setTextColor(PlateInk)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    letterSpacing = 0.02f
                    setPadding(dp(18), dp(11), dp(18), dp(11))
                    background = plate
                    maxLines = 3
                    ellipsize = TextUtils.TruncateAt.END
                }

                Toast(app).apply {
                    view = label
                    this.duration = duration
                }.show()
            } catch (e: Exception) {
                // A refused custom view must not swallow the message.
                runCatching {
                    Toast.makeText(app, text, duration).show()
                }
            }
        }

        if (Looper.myLooper() == Looper.getMainLooper()) post() else main.post(post)
    }
}

/** Posts a HALO-styled toast for this context. Safe to call from a worker thread. */
fun Context.haloToast(text: CharSequence, long: Boolean = false) = HaloToast.show(this, text, long)

/** The same, for a string resource, so callers can keep passing `R.string.…` directly. */
fun Context.haloToast(@StringRes resId: Int, long: Boolean = false) =
    HaloToast.show(this, getString(resId), long)
