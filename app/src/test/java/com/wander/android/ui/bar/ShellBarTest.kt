package com.wander.android.ui.bar

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.ui.components.GestureFilm
import com.wander.android.ui.components.forgetShotCovers
import com.wander.android.ui.components.setFilmedContent
import com.wander.android.ui.navigation.TopLevelDestination
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a finger reaches on the bar. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShellBarTest {
    @get:Rule
    val folder = TemporaryFolder()

    @After
    fun forgetCovers() = forgetShotCovers()

    private val shot = BarShot()

    private fun film(): GestureFilm {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { BarShotPage(shot) }
        return GestureFilm(activity, clock, File(folder.root, "frames")).apply { settle(SETTLE) }
    }

    private fun GestureFilm.readDown() {
        down(Page)
        slide(Page - Offset(0f, 900f), PULL)
        up()
        settle(SETTLE)
    }

    @Test
    fun aTabOpensItsPage() {
        film().apply { tap(LibraryTab); settle(SETTLE) }
        assertEquals(TopLevelDestination.LIBRARY.route, shot.route)
    }

    @Test
    fun theTabsStayAsAPageIsRead() {
        film().apply { readDown(); tap(LibraryTab); settle(SETTLE) }
        assertEquals(TopLevelDestination.LIBRARY.route, shot.route)
    }

    @Test
    fun searchOpensOverTheTabsAndCloses() {
        film().apply {
            tap(SearchTab)
            settle(SETTLE)
            assertTrue(shot.isSearching)
            tap(LibraryTab)
            settle(SETTLE)
            assertEquals(TopLevelDestination.HOME.route, shot.route)
            tap(CloseSearch)
            settle(SETTLE)
        }
        assertFalse(shot.isSearching)
    }

    @Test
    fun pullingThePlayerDownPutsItAway() {
        film().apply {
            down(Line)
            slide(Line + Offset(0f, 300f), PULL)
            up()
            settle(SETTLE)
        }
        assertFalse(shot.hasMusic)
    }

    @Test
    fun aShortPullLeavesThePlayerWhereItIs() {
        film().apply {
            down(Line)
            slide(Line + Offset(0f, 60f), PULL)
            settle(SETTLE)
            up()
            settle(SETTLE)
        }
        assertTrue(shot.hasMusic)
    }
}

private val Page = Offset(500f, 1500f)
private val Line = Offset(450f, 2140f)
private val LibraryTab = Offset(510f, 2285f)
private val SearchTab = Offset(930f, 2285f)
private val CloseSearch = Offset(975f, 2285f)
private const val PULL = 6
private const val SETTLE = 20
