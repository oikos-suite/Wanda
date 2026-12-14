package com.wander.android.ui.components

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.R
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.model.UnifiedTrack
import java.io.File
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Films the menus' premium details as a finger uses them, frame by frame at a Pixel's 1080 × 2400
 * in French, into `app/build/feature-shots/`: press, slide and release onto an action, the answer
 * "Play next" and "Add to queue" give, and a delete asked inside the sheet it came from.
 * For looking at, not asserting on: it only runs with `FEATURE_SHOTS` set.
 */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35], qualifiers = "fr-w411dp-h914dp-420dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MenuDetailsScreenshotTest {
    private val out = File("build/feature-shots")

    /** An answer from an earlier take, too old to be told again. */
    @Before
    fun forgetAnswers() = QueueAnswer.publish(
        QueuedTrack("", null, QueueKind.NEXT, null, System.nanoTime() - STALE_NANOS)
    )

    @After
    fun forgetCovers() = forgetShotCovers()

    /** Held, the menu rises under the finger; it slides onto "Play next" and lets go there. */
    @Test
    fun slideOntoPlayNext() = film("menu-glisser-relacher") { film, row, width ->
        film.down(Offset(width * 0.62f, row.center.y))
        film.frame(LONG_PRESS + SETTLE)
        film.slide(sheetLine(R.string.action_play_next), frames = 16)
        film.frame(HOLD)
        film.up()
        film.frame(ANSWER)
    }

    /** Held and let go, then a tap on "Add to queue": check, cover into the strip, its line. */
    @Test
    fun tapAddToQueue() = film("menu-ajouter-file") { film, row, width ->
        film.down(Offset(width * 0.62f, row.center.y))
        film.frame(LONG_PRESS + SETTLE)
        film.up()
        film.frame(HOLD)
        film.tap(sheetLine(R.string.action_queue))
        film.frame(ANSWER)
    }

    /** The playlist's sheet turns into the question, in place, and "Cancel" closes it. */
    @Test
    fun deleteAsksInTheSheet() = film("confirmation-dans-la-feuille", playlist = true) { film, _, _ ->
        film.frame(SETTLE * 2)
        film.tap(sheetLine(R.string.common_delete_playlist))
        film.frame(HOLD * 4)
        film.tap(sheetLine(R.string.common_cancel))
        film.frame(SETTLE * 2)
    }

    /** Where the open sheet shows the string [label], in the window. */
    private fun sheetLine(@StringRes label: Int): Offset {
        val text = RuntimeEnvironment.getApplication().getString(label)
        return checkNotNull(dialogTextBounds(text)) { "No \"$text\" in the sheet" }.center
    }

    private fun film(name: String, playlist: Boolean = false, script: (GestureFilm, Rect, Float) -> Unit) {
        assumeTrue(System.getenv("FEATURE_SHOTS") != null)
        val held = mutableStateOf<UnifiedTrack?>(null)
        val playlistMenu = mutableStateOf(playlist)
        val rows = mutableMapOf<String, Rect>()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val clock = setFilmedContent(activity) { PremiumMenuShotPage(held, playlistMenu, rows) }
        val film = GestureFilm(activity, clock, File(out, name))
        film.settle(SETTLE)
        val row = checkNotNull(rows[GestureShotTracks[MENU_ROW].id])
        script(film, row, activity.window.decorView.width.toFloat())
    }
}

private const val MENU_ROW = 4
private const val HOLD = 15
private const val LONG_PRESS = 18
private const val SETTLE = 24

/** The tile's check, the sheet going, the cover's flight and the strip's line, there and back. */
private const val ANSWER = 150
private const val STALE_NANOS = 60_000_000_000L
