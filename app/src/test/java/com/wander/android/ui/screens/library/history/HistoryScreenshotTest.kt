package com.wander.android.ui.screens.library.history

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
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
 * Films History being zoomed at a Pixel's 1080 × 2400 in French: the year opening on its month, a
 * swipe to the month before, a day opened, scrolled and pulled shut, and back out to the year. Only
 * with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HistoryScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun theYearZoomsToADayAndBack() = film("historique-zoom", dark = true) {
        frame(ENTER)
        down(Offset(300f, 900f))
        slide(Offset(800f, 910f), SWIPE)
        up()
        frame(SETTLE)
        tap(Offset(540f, 760f))
        frame(OPEN)
        down(Offset(540f, 1700f))
        slide(Offset(540f, 1000f), SWIPE)
        up()
        frame(SETTLE)
        down(Offset(540f, 900f))
        slide(Offset(540f, 2200f), PULL)
        up()
        frame(OPEN)
        tap(Offset(365f, 200f))
        frame(OPEN)
    }

    @Test
    fun aMonthInLight() = film("historique-clair", dark = false) {
        frame(ENTER)
        tap(Offset(540f, 760f))
        frame(OPEN)
    }

    private fun film(name: String, dark: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { HistoryShotPage(dark) }
        GestureFilm(activity, clock, File(out, name)).take()
    }
}

private const val ENTER = 44
private const val SWIPE = 6
private const val PULL = 12
private const val SETTLE = 20
private const val OPEN = 32
