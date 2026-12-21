package com.wander.android.ui.screens.home.deck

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
 * Films the stack of cards at the top of Home at a Pixel's 1080 × 2400 in French: dealt in, turned
 * by a finger, opened and pulled shut, and folded into the bar as the page scrolls. Only with
 * `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HomeDeckScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun cardsAreDealtTurnedAndFolded() = film("accueil-pile", dark = false) {
        frame(DEAL)
        repeat(4) {
            down(Offset(760f, 700f))
            slide(Offset(300f, 720f), SWIPE)
            up()
            frame(SETTLE)
        }
        down(Offset(540f, 900f))
        slide(Offset(540f, 60f), SCROLL)
        up()
        frame(SETTLE)
        tap(Offset(250f, 230f))
        frame(OPEN)
    }

    @Test
    fun aCardOpensAndIsPulledShut() = film("accueil-carte", dark = true) {
        frame(DEAL)
        tap(Offset(540f, 640f))
        frame(OPEN)
        down(Offset(540f, 700f))
        slide(Offset(540f, 1150f), SCROLL)
        up()
        frame(OPEN)
    }

    private fun film(name: String, dark: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { HomeDeckShotPage(dark) }
        GestureFilm(activity, clock, File(out, name)).take()
    }
}

private const val DEAL = 45
private const val SWIPE = 6
private const val SCROLL = 12
private const val SETTLE = 20
private const val OPEN = 34
