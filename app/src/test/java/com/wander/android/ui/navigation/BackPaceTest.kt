package com.wander.android.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Transition
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.BACK_SWIPE_MILLIS
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * How long the ways back take: an album's page over the grid that opened it, in the app's own
 * navigation. A page is held until the last thing moving in it has come to rest, so one slow spring
 * anywhere on it, however small, is waited on at every back.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackPaceTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    /** Exactly the swipe's own length: the finger's share of it has to be the page's share. */
    @Test
    fun aSwipedPageIsHeldByNothingButTheSwipe() {
        assertEquals(BACK_SWIPE_MILLIS.toLong(), wayBack { swipe(it) })
    }

    @Test
    fun thePageLeavesQuicklyOnAPress() {
        val took = wayBack { it.onBackPressedDispatcher.onBackPressed() }
        assertTrue("Going back took $took ms", took in 1..PRESS_MS)
    }

    /** Opens the album, goes [back], and returns how long the page's way out lasts, in ms. */
    private fun wayBack(back: GestureFilm.(ComponentActivity) -> Unit): Long {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var page: Transition<EnterExitState>? = null
        val clock = setFilmedContent(activity) { AlbumFlightShotPage(onAlbumPage = { page = it }) }
        val film = GestureFilm(activity, clock, File(folder.root, "frames"))
        film.settle(SETTLE)
        film.tap(checkNotNull(windowTextBounds(activity, "Rouge vif")) { "No album" }.center)
        film.frame(SETTLE)
        val album = checkNotNull(page) { "The album did not open" }

        film.back(activity)
        var longest = 0L
        repeat(LEAVING) {
            film.frame()
            if (album.targetState == EnterExitState.PostExit) {
                longest = maxOf(longest, TimeUnit.NANOSECONDS.toMillis(album.totalDurationNanos))
            }
        }
        assertEquals("The page is still there", EnterExitState.PostExit, album.currentState)
        return longest
    }
}

/** A back swipe from the left edge a little under half way, a step a frame, then let go. */
private fun GestureFilm.swipe(activity: ComponentActivity) {
    val back = activity.onBackPressedDispatcher
    back.dispatchOnBackStarted(BackEventCompat(0f, 0f, 0f, BackEventCompat.EDGE_LEFT))
    for (step in 1..SWIPE_STEPS) {
        back.dispatchOnBackProgressed(BackEventCompat(0f, 0f, step * SWIPE_STEP, BackEventCompat.EDGE_LEFT))
        frame()
    }
    back.onBackPressed()
}

private const val SETTLE = 24

/** Frames enough for any way back to have ended. */
private const val LEAVING = 20
private const val SWIPE_STEPS = 6
private const val SWIPE_STEP = 0.07f

/** The cover's flight home, the longest thing on the way. */
private const val PRESS_MS = 330L
