package com.wander.android.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import com.wander.android.core.database.KeystoreRobolectricRunner
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the motion every page shares, at a Pixel's 1080 × 2400 in French, into
 * `app/build/feature-shots/`: a grid loading, landing and being scrolled, then an empty page, the
 * heart, and a notice held, let go and flicked away. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MotionScreenshotTest {
    private val out = File("build/feature-shots")
    private val scene = mutableStateOf(MotionScene.LOADING)
    private val notices = SnackbarHostState()

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun aGridLoadsLandsAndScrolls() {
        val film = film("chargement-puis-grille")
        film.frame(LOADING)
        scene.value = MotionScene.ALBUMS
        film.frame(ARRIVAL)
        film.down(Offset(CENTRE_X, SCROLL_FROM_Y))
        film.slide(Offset(CENTRE_X, SCROLL_TO_Y), SCROLL)
        film.up()
        film.frame(PAUSE)
    }

    @Test
    fun anEmptyPageAHeartAndANotice() {
        scene.value = MotionScene.ALBUMS
        val film = film("page-vide-coeur-notification")
        film.frame(PAUSE)
        scene.value = MotionScene.EMPTY
        film.frame(ARRIVAL)
        film.tap(Heart)
        film.frame(PAUSE)
        film.tap(Heart)
        film.frame(PAUSE)
        CoroutineScope(Dispatchers.Main).launch {
            notices.showSnackbar(NoticeVisuals("Ajouté à la file", NoticeKind.DONE))
        }
        film.frame(PAUSE)
        film.down(Notice)
        film.slide(Notice + Offset(0f, HELD_BY), PAUSE)
        film.up()
        film.frame(PAUSE)
        film.down(Notice)
        film.slide(Notice + Offset(0f, FLICKED_BY), FLICK)
        film.up()
        film.frame(PAUSE)
    }

    private fun film(name: String): GestureFilm {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { MotionShotPage(scene.value, notices) }
        return GestureFilm(activity, clock, File(out, name)).also { it.settle(SETTLE) }
    }
}

private const val SETTLE = 12
private const val LOADING = 60
private const val ARRIVAL = 45
private const val PAUSE = 24
private const val SCROLL = 18
private const val FLICK = 4

private const val CENTRE_X = 540f
private const val SCROLL_FROM_Y = 1900f
private const val SCROLL_TO_Y = 500f

/** The heart at the end of the title's row, and the notice under the status bar, in pixels. */
private val Heart = Offset(974f, 222f)
private val Notice = Offset(CENTRE_X, 226f)
private const val HELD_BY = -90f
private const val FLICKED_BY = -260f
