package com.wander.android.ui.screens.social

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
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
 * Films the Friends lists at a Pixel's 1080 × 2400 in French, into `app/build/feature-shots/`: a
 * row held sinks and rounds its corners, then an accepted request slides out of its group and into
 * everyone, the rows around it making room. Only with `FEATURE_SHOTS`.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FriendsDetailsScreenshotTest {
    private val out = File("build/feature-shots")

    @After
    fun forgetCovers() = forgetShotCovers()

    @Test
    fun pressARowThenAcceptARequest() {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val incoming = mutableStateOf(listOf(shotProfile("Noé", 4), shotProfile("Sarah", 6)))
        val names = listOf("Camille", "Inès", "Léo", "Manon", "Yanis")
        val friends = mutableStateOf(names.mapIndexed { i, name -> shotProfile(name, i + 1) })
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { FriendsShotPage(incoming, friends) }
        val film = GestureFilm(activity, clock, File(out, "amis-appui-puis-accepter"))
        film.settle(SETTLE)
        film.frame(PAUSE)
        // Held on Léo's row: it sinks and its corners round; lifted off it, nothing opens.
        val row = checkNotNull(windowTextBounds(activity, "Léo")) { "No row for Léo" }
        film.down(Offset(row.right - row.width / 3, row.center.y))
        film.frame(PAUSE * 2)
        film.up()
        film.frame(PAUSE * 2)
        val accept = RuntimeEnvironment.getApplication().getString(R.string.common_accept)
        film.tap(checkNotNull(windowTextBounds(activity, accept)) { "No \"$accept\"" }.center)
        film.frame(SETTLE * 3)
    }
}

private const val PAUSE = 12
private const val SETTLE = 24
