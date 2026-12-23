package com.wander.android.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.listInset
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
import org.robolectric.annotation.GraphicsMode

/** The dock coming or going moves what a page leaves free at its foot, on every frame of a spring. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShellPaddingTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    private val composed = mutableListOf<String>()
    private val heights = mutableListOf<Int>()

    @Test
    fun aMovingDockLaysThePageOutAgainWithoutComposingIt() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        var foot by mutableStateOf(0.dp)
        val clock = setFilmedContent(activity) {
            Page(remember { ShellPadding(PaddingValues(top = 24.dp)) { foot } })
        }
        val film = GestureFilm(activity, clock, File(folder.root, "frames"))
        film.settle(SETTLE)
        composed.clear()
        heights.clear()

        repeat(STEPS) {
            foot += 10.dp
            film.frame()
        }
        assertEquals("Heights the page was laid out at", STEPS, heights.distinct().size)
        assertEquals("Times the page was composed", 0, composed.size)
    }

    @Composable
    private fun Page(contentPadding: PaddingValues) {
        SideEffect { composed += "page" }
        Box(Modifier.fillMaxSize().padding(contentPadding.listInset(extraBottom = 16.dp))) {
            Box(Modifier.fillMaxSize().onSizeChanged { heights += it.height })
        }
    }
}

private const val SETTLE = 10
private const val STEPS = 8
