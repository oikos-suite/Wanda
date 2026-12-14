package com.wander.android.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.components.windowTextBounds
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films a friend's face opening their profile, then a back swipe from the left edge taking the
 * profile away as a card while the face flies back to its row, at a Pixel's 1080 × 2400 in French,
 * into `app/build/feature-shots/`. The swipe is the system's predictive back, fed a step a frame.
 * Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class BackCardScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun faceOpensTheProfileThenASwipeTakesItBack() {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { BackCardShotPage() }
        val film = GestureFilm(activity, clock, File(out, "visage-puis-retour-en-carte"))
        film.settle(SETTLE)
        film.frame(PAUSE)
        film.tap(checkNotNull(windowTextBounds(activity, "Léo")) { "No row for Léo" }.center)
        film.frame(SETTLE * 2)
        val back = activity.onBackPressedDispatcher
        val y = activity.window.decorView.height * 0.4f
        back.dispatchOnBackStarted(BackEventCompat(0f, y, 0f, BackEventCompat.EDGE_LEFT))
        for (step in 1..SWIPE) {
            val progress = step / SWIPE.toFloat() * REACH
            back.dispatchOnBackProgressed(BackEventCompat(progress * WIDTH_PX, y, progress, BackEventCompat.EDGE_LEFT))
            film.frame()
        }
        film.frame(PAUSE)
        back.onBackPressed()
        film.frame(SETTLE * 2)
    }
}

private const val PAUSE = 12
private const val SETTLE = 24
private const val SWIPE = 24

/** How far through the back the finger goes before letting go. */
private const val REACH = 0.7f
private const val WIDTH_PX = 1080f
