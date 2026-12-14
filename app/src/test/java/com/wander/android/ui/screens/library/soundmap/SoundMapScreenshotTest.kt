package com.wander.android.ui.screens.library.soundmap

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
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
 * Films the sound map as a finger uses it, in French on a 411dp-wide phone: resting on a song
 * (it is heard), sliding to others, then letting go (the radio of that corner). Only with
 * `FEATURE_SHOTS` set; the frames land in `build/feature-shots`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SoundMapScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun browseTheMap() {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val area = mutableStateOf<Rect?>(null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { SoundMapShotPage(area) }
        val film = GestureFilm(activity, clock, File(out, "carte-du-son"))
        film.settle(SETTLE)
        val map = checkNotNull(area.value) { "the map was not laid out" }

        // The map takes the top of the area, above the card and the buttons.
        fun at(x: Float, y: Float) = Offset(map.left + map.width * x, map.top + map.height * MAP_SHARE * y)
        film.frame(PAUSE)
        film.down(at(0.28f, 0.62f))
        film.frame(REST)
        film.slide(at(0.46f, 0.48f), frames = SLIDE)
        film.frame(REST)
        film.slide(at(0.74f, 0.22f), frames = SLIDE)
        film.frame(REST)
        film.up()
        film.frame(AFTER)
    }
}

/** How much of the area's height the map itself takes; the card and buttons have the rest. */
private const val MAP_SHARE = 0.72f
private const val SETTLE = 24
private const val PAUSE = 20
private const val REST = 30
private const val SLIDE = 24
private const val AFTER = 45
