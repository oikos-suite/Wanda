package com.wander.android.ui.navigation

import androidx.activity.ComponentActivity
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films an album's cover flying from the grid into its page, then back by the button and by a
 * swipe, at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlbumFlightScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun coverFliesIntoTheAlbumAndBack() = film("pochette-vers-album") { activity ->
        activity.onBackPressedDispatcher.onBackPressed()
    }

    @Test
    fun coverFliesIntoTheAlbumThenASwipeFoldsItBack() = film("album-puis-retour-en-carte") { activity ->
        swipeBack(activity)
    }

    private fun film(name: String, goBack: GestureFilm.(ComponentActivity) -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { AlbumFlightShotPage() }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        film.frame(PAUSE)
        film.tap(checkNotNull(windowTextBounds(activity, "Verdure")) { "No card for Verdure" }.center)
        film.frame(SETTLE * 2)
        film.goBack(activity)
        film.frame(SETTLE * 2)
    }
}

private const val PAUSE = 12
private const val SETTLE = 24
