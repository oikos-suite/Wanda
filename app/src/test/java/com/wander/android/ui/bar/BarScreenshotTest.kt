package com.wander.android.ui.bar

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
 * Films the bar over a page of bright covers, as it is read, searched and
 * left, at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarScreenshotTest {
    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun stepsAsideForAPageBeingRead() {
        val shot = BarShot()
        film("barre", shot) {
            shot.isRead = true
            frame(SETTLE)
            shot.isRead = false
            frame(SETTLE)
            tap(LibraryButton)
            frame(SETTLE)
            shot.route = ALBUM_PAGE
            frame(SETTLE)
            tap(LineAlone)
            frame(SETTLE)
        }
    }

    @Test
    fun searchTakesTheWholeDock() = film("barre-recherche", BarShot(dark = true)) {
        tap(SearchField)
        frame(SETTLE)
    }

    @Test
    fun thePlayerIsPulledAway() {
        val shot = BarShot(glass = false)
        film("barre-rangee", shot) {
            down(Line)
            slide(Line + Offset(0f, 300f), PULL)
            up()
            frame(SETTLE)
            shot.hasMusic = true
            frame(SETTLE)
            shot.route = null
            frame(SETTLE)
        }
    }

    private fun film(name: String, shot: BarShot, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { BarShotPage(shot) }
        GestureFilm(activity, clock, File("build/feature-shots", name)).apply {
            settle(SETTLE)
            frame(2)
            take()
        }
    }
}

private val Line = Offset(450f, 2060f)
private val LineAlone = Offset(450f, 2300f)
private val SearchField = Offset(300f, 2280f)
private val LibraryButton = Offset(770f, 2280f)
private const val PULL = 8
private const val SETTLE = 20
