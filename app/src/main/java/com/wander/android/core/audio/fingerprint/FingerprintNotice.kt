package com.wander.android.core.audio.fingerprint

import android.content.Context
import android.util.Log
import androidx.work.ForegroundInfo
import com.wander.android.R
import com.wander.android.core.notification.WorkEta
import com.wander.android.core.notification.WorkProgressNotification

/**
 * The notification of one measuring run: where the sweep is, how long it has left, what is
 * being measured now.
 *
 * A foreground service when the platform allows it, which is what lifts the background time
 * limit. From Android 12 it does not while the app is in the background — the screen is off, or
 * another app is open — and `setForeground` throws `ForegroundServiceStartNotAllowedException`
 * (an [IllegalStateException]). The run still goes on, bounded by its time budget, and it used to
 * go on with nothing in the shade: the notification vanished exactly when nobody was looking at the
 * app. Such a run now posts the same notification by hand, and takes it down when it ends.
 */
internal class FingerprintNotice(
    private val context: Context,
    private val notifications: WorkProgressNotification,
    private val promote: suspend (ForegroundInfo) -> Unit,
    /** How long a hand-posted notification may outlive a process that died without ending it. */
    private val postedFor: Long
) {
    /** Null until the first [show]; then whether the run is a foreground service. */
    private var foreground: Boolean? = null

    suspend fun show(progress: FingerprintPace.Progress, lanes: Int, title: String?) {
        val text = text(progress, lanes, title)
        val headline = context.getString(R.string.notif_measuring_library)
        if (foreground != false) {
            foreground = try {
                promote(notifications.foregroundInfo(KIND, headline, text, progress.measured, progress.total))
                true
            } catch (e: IllegalStateException) {
                Log.i(TAG, "Not promoted to foreground: ${e.javaClass.simpleName}")
                false
            }
        }
        if (foreground == false) {
            notifications.post(KIND, headline, text, progress.measured, progress.total, postedFor)
        }
    }

    /** Takes down a hand-posted notification; a foreground one leaves with its worker. */
    fun clear() {
        if (foreground == false) notifications.cancel(KIND)
    }

    /** "120 songs of 4,644 · about 6 h 10 min left · 4 at once · Title", each part when known. */
    private fun text(progress: FingerprintPace.Progress, lanes: Int, title: String?): String {
        val resources = context.resources
        val now = when {
            title == null -> null
            lanes > 1 -> context.getString(R.string.fp_measuring_parallel, lanes, title)
            else -> title
        }
        return listOfNotNull(
            resources.getQuantityString(
                R.plurals.notif_measuring_progress, progress.total, progress.measured, progress.total
            ),
            progress.left?.let { WorkEta.phrase(resources, it) },
            now
        ).joinToString(" · ")
    }

    private companion object {
        const val TAG = "FingerprintIndex"
        val KIND = WorkProgressNotification.Kind.FINGERPRINT
    }
}
