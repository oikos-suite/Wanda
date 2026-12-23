package com.wander.android.ui.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import com.wander.android.core.database.KeystoreRobolectricRunner
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a track's menu builds to open, which all has to fit in the one frame the sheet starts in. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-160dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MenuSheetPagerTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    private val composed = mutableListOf<Int>()
    private var height = 0
    private var shown by mutableStateOf(false)
    private var atRest by mutableStateOf(false)
    private val state = PagerState { HEIGHTS.size }
    private lateinit var film: GestureFilm

    @Before
    fun open() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) {
            CompositionLocalProvider(LocalSheetAtRest provides remember { { atRest } }) {
                if (shown) {
                    Column {
                        MenuSheetPager(state, Modifier.onSizeChanged { height = it.height }) { page ->
                            SideEffect { composed += page }
                            Box(Modifier.fillMaxWidth().height(HEIGHTS[page].dp))
                        }
                    }
                }
            }
        }
        film = GestureFilm(activity, clock, File(folder.root, "frames"))
        // The window's own start composes everything in it a second time: a menu opens on one long up.
        film.frame(2)
        shown = true
        film.frame(2)
    }

    @Test
    fun onlyThePageOnShowIsBuiltWhileTheSheetOpens() {
        assertEquals(listOf(0), composed)
        assertEquals(HEIGHTS[0], height)
    }

    @Test
    fun theOtherPageIsReadyOnceTheSheetIsUp() {
        atRest = true
        film.frame(READY)
        assertEquals(listOf(0, 1), composed)
        assertEquals("Still as tall as the page on show", HEIGHTS[0], height)
    }

    @Test
    fun theSheetTakesTheHeightOfThePageItIsTurnedTo() {
        atRest = true
        film.frame(READY)
        state.requestScrollToPage(1)
        film.frame(SETTLE)
        assertEquals(HEIGHTS[1], height)
    }
}

private val HEIGHTS = listOf(300, 420)

/** The sheet being up is heard of in a coroutine, so the page follows a frame or more behind it. */
private const val READY = 6
private const val SETTLE = 30
