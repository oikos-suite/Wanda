package com.wander.android.ui.screens.player.lyrics

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.screens.player.face.FacesShotPage
import com.wander.android.ui.screens.player.face.ShotSong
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
    fun theCoverLightsTheWords() = film("paroles", cover = 1, dark = true) {
        frame(REST)
        tap(LyricsButton)
        frame(READ)
        down(Offset(540f, 1200f))
        slide(Offset(540f, 660f), DRAG)
        frame(HOLD)
        up()
        frame(SETTLE)
        tap(Offset(400f, 700f))
        frame(SETTLE)
        tap(LyricsButton)
        frame(SETTLE)
    }

    @Test
    fun theTimingIsBehindOneButton() = film("paroles-reglages", cover = 7, dark = false) {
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

    private fun film(name: String, cover: Int, dark: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { FacesShotPage(ShotSong(cover, START_MS), dark) }
        GestureFilm(activity, clock, File(out, name)).take()
    }
}

private val LyricsButton = Offset(137f, 2315f)
private val TuneButton = Offset(860f, 116f)
private val StaticHalf = Offset(780f, 1420f)
private const val START_MS = 9_300L
private const val REST = 10
private const val READ = 130
private const val DRAG = 16
private const val HOLD = 8
private const val SETTLE = 30
