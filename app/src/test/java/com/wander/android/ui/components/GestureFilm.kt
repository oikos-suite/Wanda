package com.wander.android.ui.components

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper

/**
 * Films one finger on [activity]: each [frame] advances the clock by [FRAME_MS] and saves the
 * screen, the activity's window with any dialog window drawn over it, as a numbered PNG in [dir].
 * The finger's events go to the activity's window, as on a phone, where a touch that started
 * there stays there even once a dialog opens over it.
 */
internal class GestureFilm(private val activity: Activity, private val dir: File) {
    private var count = 0
    private var downAt = 0L
    private var at = Offset.Zero

    init {
        dir.mkdirs()
    }

    fun frame(times: Int = 1) = repeat(times) {
        ShadowLooper.idleMainLooper(FRAME_MS, TimeUnit.MILLISECONDS)
        save()
    }

    /** Puts the finger down; its first frame is the next one, as the finger moves or waits. */
    fun down(point: Offset) {
        downAt = SystemClock.uptimeMillis()
        at = point
        send(MotionEvent.ACTION_DOWN)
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
        activity.window.decorView.dispatchTouchEvent(event)
        event.recycle()
    }

    private fun save() {
        val screen = activity.window.decorView
        val bitmap = Bitmap.createBitmap(screen.width, screen.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        screen.draw(canvas)
        ShadowDialog.getLatestDialog()?.takeIf { it.isShowing }?.window?.decorView?.draw(canvas)
        File(dir, "%03d.png".format(count++)).outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, it)
        }
        bitmap.recycle()
    }
}

/**
 * Sets [content] on [activity] in a composition whose animations run at the phone's normal
 * speed, whatever Robolectric's own window composition would use, and notes in [speed] what that
 * would have been, so a film full of cuts can be told apart from an app full of them.
 */
internal fun setFilmedContent(activity: ComponentActivity, speed: File, content: @Composable () -> Unit) {
    val normal = object : MotionDurationScale {
        override val scaleFactor = 1f
    }
    val context = AndroidUiDispatcher.Main + normal
    val recomposer = Recomposer(context)
    CoroutineScope(context).launch { recomposer.runRecomposeAndApplyChanges() }
    val probe = ComposeView(activity)
    activity.setContentView(probe)
    probe.setContent {
        LaunchedEffect(Unit) {
            speed.parentFile?.mkdirs()
            speed.writeText("default composition: ${coroutineContext[MotionDurationScale]?.scaleFactor}\n")
        }
    }
    ShadowLooper.idleMainLooper(FRAME_MS, TimeUnit.MILLISECONDS)
    val view = ComposeView(activity).apply { setParentCompositionContext(recomposer) }
    activity.setContentView(view)
    view.setContent(content)
}

/** 30 frames a second: smooth enough to judge the motion by, light enough to look through. */
internal const val FRAME_MS = 33L
private const val PNG_QUALITY = 100
