package com.wander.android.ui.components

import androidx.activity.ComponentActivity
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films a track row's swipe, both ways and both steps, and the sheet its long press opens, with
 * a swipe to the track's details, frame by frame at a Pixel's 1080 × 2400 in French, into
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

    /** Held: the sheet rises with the track's actions; a tap above it lets it go. */
    @Test
    fun holdOpensTheSheet() = film("sheet-hold", rowIndex = MENU_ROW) { film, row, width ->
        film.down(Offset(width * 0.62f, row.center.y))
        film.frame(LONG_PRESS + SETTLE)
        film.up()
        film.frame(HOLD * 2)
        film.tap(Offset(width / 2, AWAY * DENSITY))
        film.frame(SETTLE * 2)
    }

    /** Held, then a swipe across the actions: the track's details, and back. */
    @Test
    fun sheetSwipesToTheDetails() = film("sheet-info", rowIndex = MENU_ROW) { film, row, width ->
        film.down(Offset(width * 0.62f, row.center.y))
        film.frame(LONG_PRESS + SETTLE)
        film.up()
        film.frame(HOLD)
        val label = RuntimeEnvironment.getApplication().getString(R.string.action_play_next)
        val actions = checkNotNull(dialogTextBounds(label)) { "No \"$label\" in the sheet" }
        val start = Offset(width * 0.85f, actions.center.y)
        film.down(start)
        film.slide(Offset(width * 0.15f, start.y), frames = 10)
        film.up()
        film.frame(SETTLE * 2)
        film.down(Offset(width * 0.15f, start.y))
        film.slide(start, frames = 10)
        film.up()
        film.frame(SETTLE * 2)
    }

    private fun film(name: String, rowIndex: Int = SWIPE_ROW, script: (GestureFilm, Rect, Float) -> Unit) {
        assumeTrue(System.getenv("GESTURE_SHOTS") != null)
        val held = mutableStateOf<UnifiedTrack?>(null)
        val rows = mutableMapOf<String, Rect>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { GestureShotPage(held, rows) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        val row = checkNotNull(rows[GestureShotTracks[rowIndex].id])
        script(film, row, activity.window.decorView.width.toFloat())
    }
}

private const val SWIPE_ROW = 2
private const val MENU_ROW = 6
private const val STEP_ONE = 0.38f
private const val STEP_TWO = 0.66f
private const val HOLD = 15
private const val LONG_PRESS = 18
private const val SETTLE = 24
private const val DENSITY = 2.625f

/** Where, in dp from the top, a tap lands above the sheet. */
private const val AWAY = 100f
