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

    @Test
    fun aButtonOpensItsPage() {
        film().apply { tap(LibraryButton); settle(SETTLE) }
        assertEquals(TopLevelDestination.LIBRARY.route, shot.route)
    }

    @Test
    fun aTapOnTheFieldIsEnoughToType() {
        film().apply { tap(SearchField); settle(SETTLE) }
        assertTrue(shot.isSearching)
    }

    @Test
    fun nothingIsLeftToPressWhereTheDockSteppedAside() {
        shot.isRead = true
        shot.hasMusic = false
        film().apply { tap(LibraryButton); settle(SETTLE) }
        assertEquals(TopLevelDestination.HOME.route, shot.route)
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

private val Line = Offset(450f, 2060f)
private val SearchField = Offset(300f, 2280f)
private val LibraryButton = Offset(770f, 2280f)
private const val PULL = 6
private const val SETTLE = 20
