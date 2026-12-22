package com.wander.android.ui.screens.player.lyrics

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
 * Films the player turning into its lyrics at a Pixel's 1080 × 2400 in French: the cover shrinking
 * to the corner, the light moving with the lines, a drag through them, a tap on one, and back. Only
 * with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LyricsScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun theCoverLightsTheWords() = film("paroles", cover = "2", dark = true) {
        frame(REST)
        tap(LyricsButton)
        frame(READ)
        down(Offset(540f, 1300f))
        slide(Offset(540f, 760f), DRAG)
        frame(HOLD)
        up()
        frame(SETTLE)
        tap(Offset(400f, 700f))
        frame(SETTLE)
        tap(CloseButton)
        frame(SETTLE)
    }

    @Test
    fun theTimingIsBehindOneButton() = film("paroles-reglages", cover = "8", dark = false) {
        frame(REST)
        tap(LyricsButton)
        frame(SETTLE)
        tap(TuneButton)
        frame(SETTLE)
        tap(StaticHalf)
        frame(SETTLE)
        down(Offset(500f, 130f))
        slide(Offset(500f, 900f), DRAG)
        up()
        frame(SETTLE)
    }

    private fun film(name: String, cover: String, dark: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { LyricsShotPage(cover, dark) }
        GestureFilm(activity, clock, File(out, name)).take()
    }
}

private val LyricsButton = Offset(930f, 1240f)
private val CloseButton = Offset(975f, 95f)
private val TuneButton = Offset(965f, 2275f)
private val StaticHalf = Offset(780f, 1900f)
private const val REST = 10
private const val READ = 130
private const val DRAG = 16
private const val HOLD = 8
private const val SETTLE = 30
