package com.wander.android.ui.navigation

import androidx.activity.ComponentActivity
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
 * Films a pushed page scrolling under its header and a notice dropping in over it, once as frosted
 * glass and once solid as before, at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`.
 * Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeaderGlassScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun glass() = film("verre-depoli-entete", glass = true)

    @Test
    fun solidAsBefore() = film("entete-opaque-avant", glass = false)

    private fun film(name: String, glass: Boolean) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { HeaderGlassShotPage(glass) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.frame(TAKE)
    }
}

/** The 4-second scroll and the notice settling after it, at 30 frames a second. */
private const val TAKE = 150
