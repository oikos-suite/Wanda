package com.wander.android.ui.components

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.model.UnifiedTrack
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films a track row's swipe, both ways and both steps, and its menu sheet, opened by a long press
 * and by the row's ⋯, frame by frame at a Pixel's 1080 × 2400 in French, into
 * `app/build/gesture-shots/`.
 * For looking at, not asserting on: it only runs with `GESTURE_SHOTS` set, which the gesture
 * screenshots workflow does. Robolectric has no downloadable fonts, so the type is the platform's
 * fallback, and no network, so each cover is a gradient of its own colours ([installShotCovers]).
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TrackGestureScreenshotTest {
    private val out = File("build/gesture-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun swipeRightPlaysNextThenQueues() = film("swipe-right") {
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
    fun swipeLeftLikesThenAddsToAPlaylist() = film("swipe-left") {
        val start = Offset(width * 0.8f, row.center.y)
        film.down(start)
        film.slide(start - Offset(width * STEP_ONE, 0f), frames = 12)
        film.frame(HOLD)
        film.slide(start - Offset(width * STEP_TWO, 0f), frames = 10)
        film.frame(HOLD)
        film.up()
        film.frame(SETTLE)
    }

    /** Held: the sheet rises and the cover flies into its header; a tap above flies it home. */
    @Test
    fun holdOpensTheSheet() = film("sheet-hold", rowIndex = MENU_ROW) {
        film.down(Offset(width * 0.62f, row.center.y))
        film.frame(LONG_PRESS + SETTLE)
        film.up()
        film.frame(HOLD)
        film.tap(Offset(width / 2, ABOVE_SHEET * DENSITY))
        film.frame(SETTLE * 2)
    }

    /**
     * As a row's ⋯ opens it, with no row to fly from: the cover arrives with the sheet. More then
     * grows the sheet, and a pull on its header takes it down.
     */
    @Test
    fun moreOpensTheSheetThenGrowsIt() = film("sheet-more", rowIndex = MENU_ROW) {
        val track = GestureShotTracks[MENU_ROW]
        held.value = track
        film.frame(SETTLE * 2)
        val more = checkNotNull(dialogTextBounds(activity.getString(R.string.track_menu_more)))
        film.tap(more.center)
        film.frame(SETTLE * 2)
        val title = checkNotNull(dialogTextBounds(track.title)).center
        film.down(title)
        film.slide(title + Offset(0f, PULL * DENSITY), frames = 16)
        film.up()
        film.frame(SETTLE * 2)
    }

    private fun film(name: String, rowIndex: Int = SWIPE_ROW, script: Take.() -> Unit) {
        assumeTrue(System.getenv("GESTURE_SHOTS") != null)
        val held = mutableStateOf<UnifiedTrack?>(null)
        val rows = mutableMapOf<String, Rect>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { GestureShotPage(held, rows, TrackMenuAnchor()) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        val row = checkNotNull(rows[GestureShotTracks[rowIndex].id])
        Take(activity, film, row, activity.window.decorView.width.toFloat(), held).script()
    }

    /** What a take's script works with: the film, the row it aims at, and the page's held track. */
    private class Take(
        val activity: Activity,
        val film: GestureFilm,
        val row: Rect,
        val width: Float,
        val held: MutableState<UnifiedTrack?>
    )
}

private const val SWIPE_ROW = 2
private const val MENU_ROW = 6
private const val STEP_ONE = 0.38f
private const val STEP_TWO = 0.66f
private const val HOLD = 15
private const val LONG_PRESS = 18
private const val SETTLE = 24
private const val DENSITY = 2.625f

/** Where, in dp from the top, a tap lands on the dimmed page above the sheet. */
private const val ABOVE_SHEET = 100f

/** How far, in dp, the sheet is pulled down: past a quarter of its height, so it falls. */
private const val PULL = 260f
