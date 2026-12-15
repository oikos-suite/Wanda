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
 * Films an album's cover flying from the grid into its page, then back, at a Pixel's 1080 × 2400
 * in French, into `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlbumFlightScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun coverFliesIntoTheAlbumAndBack() {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { AlbumFlightShotPage() }
        val film = GestureFilm(activity, clock, File(out, "pochette-vers-album"))
        film.settle(SETTLE)
        film.frame(PAUSE)
        film.tap(checkNotNull(windowTextBounds(activity, "Verdure")) { "No card for Verdure" }.center)
        film.frame(SETTLE * 2)
        flightLog("back t=${android.os.SystemClock.uptimeMillis()}")
        activity.onBackPressedDispatcher.onBackPressed()
        repeat(SETTLE * 2) {
            flightLog("frame ${it + 62} t=${android.os.SystemClock.uptimeMillis()}")
            film.frame()
        }
    }
}

private const val PAUSE = 12
private const val SETTLE = 24

internal fun flightLog(line: String) {
    File("build/feature-shots").mkdirs()
    File("build/feature-shots/flight-log.txt").appendText(line + "\n")
}
