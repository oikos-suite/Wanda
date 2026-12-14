package com.wander.android.ui.navigation

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateOf
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.popupTextBounds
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
 * Films a dock button held: its shortcuts rise above it, the finger slides onto one and lets go,
 * at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DockShortcutsScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    /** Library held, then a slide up the list onto Albums, without lifting in between. */
    @Test
    fun holdLibraryThenSlideToAlbums() =
        film("dock-raccourcis-bibliotheque", R.string.nav_library, R.string.library_tab_albums)

    /** Friends held, then a slide onto Messages. */
    @Test
    fun holdFriendsThenSlideToMessages() = film("dock-raccourcis-amis", R.string.nav_friends, R.string.inbox_title)

    private fun film(name: String, @StringRes button: Int, @StringRes shortcut: Int) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val opened = mutableStateOf<DockShortcut?>(null)
        val clock = setFilmedContent(activity) { DockShotPage(opened) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        film.frame(PAUSE)
        val app = RuntimeEnvironment.getApplication()
        val held = checkNotNull(windowTextBounds(activity, app.getString(button))) { "No dock button" }
        film.down(held.center)
        film.frame(LONG_PRESS + PAUSE)
        val row = checkNotNull(popupTextBounds(activity, app.getString(shortcut))) { "No shortcut" }
        film.slide(row.center, frames = 14)
        film.frame(PAUSE)
        film.up()
        film.frame(SETTLE * 2)
    }
}

private const val PAUSE = 12
private const val LONG_PRESS = 18
private const val SETTLE = 24
