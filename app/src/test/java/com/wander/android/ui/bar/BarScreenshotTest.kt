package com.wander.android.ui.bar

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.navigation.TopLevelDestination
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the bar over a page of bright covers, folding as it is read and unfolding on the way back,
 * at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BarScreenshotTest {
    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun foldsAsThePageIsRead() = film("barre", BarShot()) {
        down(Page)
        slide(Page - Offset(0f, 900f), PULL)
        up()
        frame(SETTLE)
        down(Page - Offset(0f, 900f))
        slide(Page, PULL)
        up()
        frame(SETTLE)
        tap(LibraryTab)
        frame(SETTLE)
        tap(Line)
        frame(SETTLE)
    }

    @Test
    fun theFoldedBarSearches() = film("barre-recherche", BarShot(dark = true)) {
        down(Page)
        slide(Page - Offset(0f, 900f), PULL)
        up()
        settle(SETTLE)
        tap(FoldedSearch)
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
            shot.hasTabs = false
            shot.route = null
            frame(SETTLE)
        }
    }

    @Test
    fun oneTabToAnother() {
        val shot = BarShot(hasMusic = false)
        film("barre-onglets", shot) {
            shot.route = TopLevelDestination.FRIENDS.route
            frame(SETTLE)
            tap(EmptyField)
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

private val Page = Offset(500f, 1500f)
private val Line = Offset(450f, 2120f)
private val LibraryTab = Offset(390f, 2285f)
private val EmptyField = Offset(850f, 2285f)
private val FoldedSearch = Offset(970f, 2290f)
private const val PULL = 8
private const val SETTLE = 20
