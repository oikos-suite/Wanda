package com.wander.android.ui.components

import android.app.Activity
import android.app.Dialog
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.ComposeView
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper

/**
 * Films one finger on [activity], whose content was set with [setFilmedContent]: each [frame]
 * advances the clock by [FRAME_MS], hands Compose one frame at that time on [clock], and saves the
 * screen, the activity's window with any dialog window drawn over it, as a numbered PNG in [dir].
 * Each touch goes to the window on top when it starts, as on a phone: the activity's, or a dialog's
 * once one is open, and it stays with that window until it lifts, even if a dialog opens meanwhile.
 */
internal class GestureFilm(
    private val activity: Activity,
    private val clock: BroadcastFrameClock,
    private val dir: File
) {
    private var count = 0
    private var downAt = 0L
    private var at = Offset.Zero
    private var target: View = activity.window.decorView

    init {
        dir.mkdirs()
    }

    fun frame(times: Int = 1) = repeat(times) {
        tick()
        save()
    }

    /** Lets [frames] frames go by without filming them, for the page to settle before the take. */
    fun settle(frames: Int) = repeat(frames) { tick() }

    private fun tick() {
        ShadowLooper.idleMainLooper(FRAME_MS, TimeUnit.MILLISECONDS)
        // What the finger changed since the last frame reaches the screen in this one, as on a
        // phone, where the frame applies it before drawing: without this, a drag that moves a
        // layer showed only every other frame.
        Snapshot.sendApplyNotifications()
        clock.sendFrame(TimeUnit.MILLISECONDS.toNanos(SystemClock.uptimeMillis()))
        ShadowLooper.idleMainLooper()
    }

    /** Puts the finger down; its first frame is the next one, as the finger moves or waits. */
    fun down(point: Offset) {
        downAt = SystemClock.uptimeMillis()
        at = point
        target = openDialog()?.window?.decorView ?: activity.window.decorView
        send(MotionEvent.ACTION_DOWN)
    }

    /** A quick tap at [point]: down, one frame, up. */
    fun tap(point: Offset) {
        down(point)
        frame()
        up()
    }

    /** Moves the finger to [to] in [frames] even steps, a frame each. */
    fun slide(to: Offset, frames: Int) {
        val from = at
        for (step in 1..frames) {
            at = from + (to - from) * (step / frames.toFloat())
            send(MotionEvent.ACTION_MOVE)
            frame()
        }
    }

    fun up() {
        send(MotionEvent.ACTION_UP)
        frame()
    }

    private fun send(action: Int) {
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_FINGER
        }
        val coords = MotionEvent.PointerCoords().apply {
            x = at.x
            y = at.y
            pressure = 1f
            size = 1f
        }
        val event = MotionEvent.obtain(
            downAt, SystemClock.uptimeMillis(), action, 1, arrayOf(properties), arrayOf(coords),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0
        )
        target.dispatchTouchEvent(event)
        event.recycle()
    }

    private fun save() {
        val screen = activity.window.decorView
        val bitmap = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        screen.draw(canvas)
        openDialog()?.window?.decorView?.draw(canvas)
        File(dir, "%03d.png".format(count++)).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
        }
        bitmap.recycle()
    }
}

/** The dialog on top of the screen, if one is showing. */
internal fun openDialog(): Dialog? = ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }

/**
 * Sets [content] on [activity] in a composition that keeps film time. Robolectric's own drives
 * animations and waits by the wall clock, and saving a frame takes longer than most springs last,
 * so every animation was filmed as a cut. Here frames come only from the returned clock, which
 * [GestureFilm] ticks once a frame at the looper's time, and waits, such as the long press's, are
 * posted to the main looper, which keeps that time too.
 */
internal fun setFilmedContent(activity: ComponentActivity, content: @Composable () -> Unit): BroadcastFrameClock {
    val clock = BroadcastFrameClock()
    val context = Dispatchers.Main + clock
    val recomposer = Recomposer(context)
    CoroutineScope(context).launch { recomposer.runRecomposeAndApplyChanges() }
    val view = ComposeView(activity).apply { setParentCompositionContext(recomposer) }
    activity.setContentView(view)
    view.setContent(content)
    return clock
}

/** 30 frames a second: smooth enough to judge the motion by, light enough to look through. */
internal const val FRAME_MS = 33L
private const val PNG_QUALITY = 100
