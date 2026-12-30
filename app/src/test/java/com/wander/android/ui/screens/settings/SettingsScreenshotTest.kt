package com.wander.android.ui.screens.settings

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import com.wander.android.R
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the settings in the Oikos design system, at a Pixel's 1080 × 2400 in French, into
 * `app/build/feature-shots/`: the hub's tiles rising in and one held, in both themes, and a page
 * pushed up by a finger, its large title folding into the glass bar the rows then pass under. Then
 * the steps of signing in with kolbxyz, and of opening the vault, and the Navidrome server's home
 * address wherever it is asked for or shown.
 * Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun hubLight() = hub("reglages-accueil-clair", dark = false)

    @Test
    fun hubDark() = hub("reglages-accueil-sombre", dark = true)

    @Test
    fun pageLight() = page("reglages-page-clair", dark = false)

    @Test
    fun pageDark() = page("reglages-page-sombre", dark = true)

    @Test
    fun kolbxyzLight() = still("reglages-kolbxyz-clair") { KolbxyzShotPage(dark = false) }

    @Test
    fun kolbxyzDark() = still("reglages-kolbxyz-sombre") { KolbxyzShotPage(dark = true) }

    @Test
    fun vaultLight() = still("reglages-coffre-clair") { VaultDoorShotPage(dark = false) }

    @Test
    fun vaultDark() = still("reglages-coffre-sombre") { VaultDoorShotPage(dark = true) }

    @Test
    fun homeAddressRowsLight() = still("reglages-connexions-clair") { ConnectionsShotPage(dark = false) }

    @Test
    fun homeAddressRowsDark() = still("reglages-connexions-sombre") { ConnectionsShotPage(dark = true) }

    @Test
    fun homeAddressDialogLight() =
        still("adresse-maison-dialogue-clair") { HomeAddressDialogShotPage(dark = false, refused = false) }

    @Test
    fun homeAddressDialogRefused() =
        still("adresse-maison-dialogue-refus-sombre") { HomeAddressDialogShotPage(dark = true, refused = true) }

    @Test
    fun homeAddressNotice() = still("adresse-maison-avis-clair") { HomeAddressNoticeShotPage(dark = false) }

    @Test
    fun navidromeLoginLight() = still("connexion-subsonic-clair") { NavidromeLoginShotPage(dark = false) }

    @Test
    fun navidromeLoginDark() = still("connexion-subsonic-sombre") { NavidromeLoginShotPage(dark = true) }

    private fun still(name: String, page: @Composable () -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity, page)
        GestureFilm(activity, clock, File(out, name)).frame(PAUSE)
    }

    /** The tiles rise in one after another; then Look and feel is held, and let go. */
    private fun hub(name: String, dark: Boolean) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { SettingsHubShotPage(dark) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.frame(ARRIVAL)
        val label = RuntimeEnvironment.getApplication().getString(R.string.settings_category_look_feel)
        val tile = checkNotNull(windowTextBounds(activity, label)) { "No Look and feel tile" }
        film.down(tile.center)
        film.frame(HOLD)
        film.up()
        film.frame(PAUSE)
    }

    /** Two pushes up the page, then the finger brings it back down to the top. */
    private fun page(name: String, dark: Boolean) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { SettingsPageShotPage(dark) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.frame(PAUSE)
        repeat(2) {
            push(film, from = LOW, to = HIGH)
            film.frame(PAUSE)
        }
        push(film, from = HIGH, to = LOW)
        film.frame(PAUSE)
    }

    private fun push(film: GestureFilm, from: Float, to: Float) {
        film.down(Offset(FINGER_X, from))
        film.slide(Offset(FINGER_X, to), frames = PUSH)
        film.up()
    }
}

/** Long enough for the seven tiles' staggered rise to settle, at 30 frames a second. */
private const val ARRIVAL = 45
private const val HOLD = 15
private const val PAUSE = 20
private const val PUSH = 24
private const val FINGER_X = 540f
private const val LOW = 1900f
private const val HIGH = 900f
