package com.wander.android.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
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
 * The app's main pages, light and dark, at a Pixel's 1080 × 2400 in French, one picture each, into
 * `app/build/feature-shots/`. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PagesScreenshotTest {
    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun home() = shoot("page-accueil") { ShotHome() }

    @Test
    fun library() = shoot("page-bibliotheque") { ShotLibrary() }

    @Test
    fun album() = shoot("page-album") { ShotRecord() }

    @Test
    fun playlist() = shoot("page-playlist") { ShotPlaylist() }

    @Test
    fun artist() = shoot("page-artiste") { ShotArtist() }

    @Test
    fun search() = shoot("page-recherche") { ShotSearch() }

    @Test
    @Config(qualifiers = "fr-w411dp-h960dp-420dpi")
    fun playerWithoutLyrics() = shoot("page-lecteur-sans-paroles") { dark ->
        FacesShotPage(ShotSong(cover = 4, startMs = 60_000L, isSung = false), dark)
    }

    @Test
    @Config(qualifiers = "fr-w411dp-h960dp-420dpi")
    fun player() = shoot("page-lecteur") { dark ->
        FacesShotPage(ShotSong(cover = 0, startMs = 60_000L), dark)
    }

    private fun shoot(name: String, page: @Composable (dark: Boolean) -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        listOf(false, true).forEach { dark ->
            val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
            val clock = setFilmedContent(activity) { PagesShotPage(dark) { page(dark) } }
            val suffix = if (dark) "sombre" else "clair"
            with(GestureFilm(activity, clock, File("build/feature-shots", "$name-$suffix"))) {
                settle(LOAD)
                // The cover's colour is read on another thread, by the clock on the wall.
                Thread.sleep(READING_MS)
                settle(SETTLE)
                frame()
            }
        }
    }
}

private const val LOAD = 10
private const val READING_MS = 500L
private const val SETTLE = 60
