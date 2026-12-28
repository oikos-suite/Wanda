package com.wander.android.ui.screens.player.lens

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
 * Films the seek bar opening into its lens at a Pixel's 1080 × 2400 in French: a drag along the
 * song, the finger raised for finer steps, and let go. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LensScreenshotTest {
    private val out = File("build/feature-shots")
    private var bar = Rect.Zero

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun theSeekBarOpensUnderTheFinger() = film("loupe", cover = 1, dark = true, isMeasured = true) {
        frame(REST)
        down(onBar(0.2f))
        slide(onBar(0.55f), DRAG)
        frame(HOLD)
        slide(onBar(0.55f, raised = 420f), RAISE)
        slide(onBar(0.75f, raised = 420f), DRAG)
        frame(HOLD)
        up()
        frame(SETTLE)
    }

    @Test
    fun anUnmeasuredTrackIsRuledInSeconds() = film("loupe-mesure", cover = 7, dark = false, isMeasured = false) {
        frame(REST)
        down(onBar(0.4f))
        frame(HOLD)
        slide(onBar(0.62f), DRAG)
        frame(SETTLE)
        up()
        frame(SETTLE)
    }

    @Test
    fun overTheLyricsItNamesTheLine() = film("loupe-paroles", cover = 1, dark = false, isMeasured = true) {
        settle(REST)
        tap(LyricsButton)
        settle(SETTLE)
        down(onBar(0.3f))
        slide(onBar(0.55f), DRAG)
        frame(HOLD)
        up()
        frame(SETTLE)
    }

    private fun onBar(at: Float, raised: Float = 0f) =
        Offset(bar.left + bar.width * at, bar.top + bar.height * TRACK_AT - raised)

    private fun film(name: String, cover: Int, dark: Boolean, isMeasured: Boolean, take: GestureFilm.() -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val song = ShotSong(cover, START_MS, isMeasured)
        val clock = setFilmedContent(activity) {
            FacesShotPage(song, dark) { bar = it }
        }
        GestureFilm(activity, clock, File(out, name)).take()
    }
}

private val LyricsButton = Offset(137f, 2315f)

/** How far down the seek bar its track is: the times are under it. */
private const val TRACK_AT = 0.36f
private const val START_MS = 41_000L
private const val REST = 12
private const val DRAG = 40
private const val RAISE = 16
private const val HOLD = 14
private const val SETTLE = 34
