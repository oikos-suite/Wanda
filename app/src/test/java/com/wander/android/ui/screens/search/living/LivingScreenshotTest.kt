package com.wander.android.ui.screens.search.living

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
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
 * Films a library's covers rearranging into answers at a Pixel's 1080 × 2400 in French, letter by
 * letter, and back. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LivingScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun coversRearrangeAtEveryLetter() =
        film("recherche", dark = true, "c", "co", "con", "c", "", "s", "so", "o", "oc", "")

    @Test
    fun theSameInLight() = film("recherche-clair", dark = false, "o", "oc", "")

    private fun film(name: String, dark: Boolean, vararg typed: String) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val query = mutableStateOf("")
        val clock = setFilmedContent(activity) { LivingShotPage({ query.value }, dark) }
        with(GestureFilm(activity, clock, File(out, name))) {
            frame(REST)
            typed.forEach {
                query.value = it
                Snapshot.sendApplyNotifications()
                frame(READ)
            }
        }
    }
}

private const val REST = 16
private const val READ = 24
