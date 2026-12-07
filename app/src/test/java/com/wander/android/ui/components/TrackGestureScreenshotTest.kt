package com.wander.android.ui.components

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.model.UnifiedTrack
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Films a track row's swipe, both ways and both steps, and its long-press arc with a slide onto
 * one of its shapes, frame by frame at a Pixel's 1080 × 2400, into `app/build/gesture-shots/`.
 * For looking at, not asserting on: it only runs with `GESTURE_SHOTS` set, which the gesture
 * screenshots workflow does. Robolectric has neither the downloadable fonts nor network pictures,
 * so the type is the platform's fallback and the covers are placeholders.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrackGestureScreenshotTest {
    private val out = File("build/gesture-shots")

    @Test
    fun swipeRightPlaysNextThenQueues() = film("swipe-right") { film, row, width ->
        val start = Offset(width * 0.2f, row.center.y)
        film.down(start)
        film.slide(start + Offset(width * STEP_ONE, 0f), frames = 12)
        film.frame(HOLD)
        film.slide(start + Offset(width * STEP_TWO, 0f), frames = 10)
        film.frame(HOLD)
        film.up()
        film.frame(SETTLE)
    }

    @Test
    fun swipeLeftLikesThenAddsToAPlaylist() = film("swipe-left") { film, row, width ->
        val start = Offset(width * 0.8f, row.center.y)
        film.down(start)
        film.slide(start - Offset(width * STEP_ONE, 0f), frames = 12)
        film.frame(HOLD)
        film.slide(start - Offset(width * STEP_TWO, 0f), frames = 10)
        film.frame(HOLD)
        film.up()
        film.frame(SETTLE)
    }

    @Test
    fun holdThenSlideOntoTheArc() = film("arc", rowIndex = ARC_ROW) { film, row, width ->
        val touch = Offset(width * 0.62f, row.center.y)
        film.down(touch)
        // The long press, then the row lifting and the arc fanning out.
        film.frame(LONG_PRESS + SETTLE)
        val shapes = arcCenters(row, touch.x, width)
        film.slide(shapes[1], frames = 10)
        film.frame(HOLD)
        film.slide(shapes[2], frames = 6)
        film.frame(HOLD)
        film.up()
        film.frame(SETTLE)
    }

    private fun film(
        name: String,
        rowIndex: Int = SWIPE_ROW,
        script: (GestureFilm, Rect, Float) -> Unit
    ) {
        assumeTrue(System.getenv("GESTURE_SHOTS") != null)
        // Waits inside gestures, such as the long press's, otherwise run on the wall clock, which
        // here is however long saving the frames takes; on the main looper they keep film time.
        System.setProperty("kotlinx.coroutines.main.delay", "true")
        val held = mutableStateOf<UnifiedTrack?>(null)
        val rows = mutableMapOf<String, Rect>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        // Robolectric starts with the phone's animations off, which would film every spring as a cut.
        Settings.Global.putFloat(activity.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        activity.setContent { GestureShotPage(held, rows, TrackMenuAnchor()) }
        ShadowLooper.idleMainLooper(SETTLE_MS, TimeUnit.MILLISECONDS)
        val row = checkNotNull(rows[GestureShotTracks[rowIndex].id])
        script(GestureFilm(activity, File(out, name)), row, activity.window.decorView.width.toFloat())
    }

    /** Where the arc's shapes sit, laid out as `MenuArc` lays them out: five, the swiping row's. */
    private fun arcCenters(row: Rect, touchX: Float, width: Float): List<Offset> {
        val px = DENSITY
        val measures = ArcMeasures(104 * px, 56 * px, 10 * px, 12 * px, 48 * px)
        return planArc(ARC_SHAPES, row, touchX, width, ceiling = 0f, m = measures).centers
    }
}

private const val SWIPE_ROW = 2
private const val ARC_ROW = 6
private const val ARC_SHAPES = 5
private const val STEP_ONE = 0.38f
private const val STEP_TWO = 0.66f
private const val HOLD = 15
private const val LONG_PRESS = 18
private const val SETTLE = 24
private const val SETTLE_MS = 2_000L
private const val DENSITY = 2.625f
