package com.wander.android.ui.screens.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.TrackMenuAnchor
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films a long press held on each kind of track Home shows — a row of the lead shelf's pager, a
 * card of a carousel, a swiping row, a large card — with the finger trembling a little while it is
 * held, as a thumb does, then lifting. Like the track gestures, only with `GESTURE_SHOTS` set.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeHoldScreenshotTest {
    private val out = File("build/gesture-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun holdAPagerRow() = film("home-pager-row", HomeHoldPlace.PAGER_ROW) { bounds, _ ->
        Offset(bounds.left + bounds.width * 0.6f, bounds.top + PAGER_ROW_MIDDLE * DENSITY)
    }

    @Test
    fun holdACard() = film("home-card", HomeHoldPlace.CARD) { bounds, _ -> bounds.center }

    @Test
    fun holdAListRow() = film("home-list-row", HomeHoldPlace.LIST_ROW) { bounds, width ->
        Offset(width * 0.62f, bounds.center.y)
    }

    @Test
    fun holdALargeCard() = film("home-large-card", HomeHoldPlace.LARGE_CARD, startAt = LIST_TITLE) { bounds, _ ->
        Offset(bounds.left + LARGE_CARD_MIDDLE * DENSITY, bounds.top + LARGE_CARD_MIDDLE * DENSITY)
    }

    /** Held, then carried off: past the menu, the cover comes away for a bridge. */
    @Test
    fun holdACardThenCarryIt() = film("home-card-carry", HomeHoldPlace.CARD, carry = true) { bounds, _ ->
        bounds.center
    }

    @Test
    fun holdAListRowThenCarryIt() = film("home-list-row-carry", HomeHoldPlace.LIST_ROW, carry = true) { bounds, width ->
        Offset(width * 0.62f, bounds.center.y)
    }

    private fun film(
        name: String,
        place: HomeHoldPlace,
        startAt: Int = 0,
        carry: Boolean = false,
        aim: (Rect, Float) -> Offset
    ) {
        assumeTrue(System.getenv("GESTURE_SHOTS") != null)
        val held = mutableStateOf<UnifiedTrack?>(null)
        val places = mutableMapOf<HomeHoldPlace, Rect>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { HomeHoldShotPage(held, places, TrackMenuAnchor(), startAt) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        val bounds = checkNotNull(places[place]) { "$place was not laid out" }
        val touch = aim(bounds, activity.window.decorView.width.toFloat())
        film.down(touch)
        film.frame(LONG_PRESS + SETTLE)
        // A thumb held still is never quite still: a few pixels this way and that.
        film.slide(touch + Offset(TREMBLE, TREMBLE * 2), frames = 3)
        film.slide(touch - Offset(TREMBLE, 0f), frames = 3)
        film.frame(HOLD)
        if (carry) {
            film.slide(touch + Offset(0f, CARRY * DENSITY), frames = 12)
            film.frame(HOLD)
        }
        film.up()
        film.frame(SETTLE)
    }
}

/** Where to press: the middle of the pager's first row, and of a large card's cover, in dp. */
private const val PAGER_ROW_MIDDLE = 34f
private const val LARGE_CARD_MIDDLE = 60f
private const val TREMBLE = 6f

/** How far down, in dp, a carry takes the finger: well past the menu's reach. */
private const val CARRY = 160f

/** The list's title before Home's swiping rows, to start the page at for the large cards. */
private const val LIST_TITLE = 2
private const val HOLD = 15
private const val LONG_PRESS = 18
private const val SETTLE = 24
private const val DENSITY = 2.625f
