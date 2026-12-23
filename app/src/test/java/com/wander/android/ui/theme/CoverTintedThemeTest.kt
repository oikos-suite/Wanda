package com.wander.android.ui.theme

import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config

/**
 * What a new cover costs. The app's colours are read by everything on screen, so every change of
 * them composes every screen anew: a colour that eases in does it on each frame, for as long as it
 * eases, at the very moment a song starts.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class CoverTintedThemeTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun aNewCoverRecoloursTheAppOnce() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var seed by mutableStateOf<Color?>(null)
        val colours = mutableListOf<Color>()
        val clock = setFilmedContent(activity) {
            CoverTintedTheme(seedColor = seed, base = lightColorScheme(), dark = false, amoled = false) {
                val primary = MaterialTheme.colorScheme.primary
                SideEffect { colours += primary }
            }
        }
        val film = GestureFilm(activity, clock, File(folder.root, "frames"))
        film.settle(SETTLE)
        colours.clear()

        for (cover in listOf(Color.Red, Color.Blue, null)) {
            seed = cover
            film.settle(SETTLE)
        }
        assertEquals("Recoloured with ${colours.size} colours", COVERS, colours.size)
    }
}

/** Frames enough for any of the theme's springs to have come to rest. */
private const val SETTLE = 60
private const val COVERS = 3
