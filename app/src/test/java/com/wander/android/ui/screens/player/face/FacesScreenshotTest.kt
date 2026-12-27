package com.wander.android.ui.screens.player.face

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
 * Films the player going from its cover to the queue, across to the lyrics and back, at a Pixel's
 * 1080 × 2400 in French, over controls that stay where they are. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FacesScreenshotTest {
    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun oneSurfaceThreeFaces() = film("faces", cover = 1, dark = true) {
        settle(REST)
        frame()
        tap(QueueButton)
        frame(SETTLE)
        tap(LyricsButton)
        frame(SETTLE)
        tap(LyricsButton)
        frame(SETTLE)
    }

    @Test
    fun theQueueIsPulledDown() = film("faces-pulled", cover = 7, dark = false) {
        settle(REST)
        frame()
        tap(QueueButton)
        settle(SETTLE)
        down(Offset(500f, 700f))
        slide(Offset(500f, 1500f), PULL)
        up()
        frame(SETTLE)
    }

    @Test
    @Config(qualifiers = "fr-w914dp-h411dp-land-420dpi")
    fun onItsSide() = film("faces-sideways", cover = 1, dark = true) {
        settle(REST)
        frame()
        tap(Offset(2263f, 995f))
        settle(SETTLE)
        frame()
        tap(Offset(1337f, 995f))
        settle(SETTLE)
        frame()
    }

    private fun film(name: String, cover: Int, dark: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { FacesShotPage(ShotSong(cover, startMs = 14_000L), dark) }
        GestureFilm(activity, clock, File("build/feature-shots", name)).take()
    }
}

private val LyricsButton = Offset(137f, 2315f)
private val QueueButton = Offset(942f, 2315f)
private const val REST = 12
private const val PULL = 20
private const val SETTLE = 34
