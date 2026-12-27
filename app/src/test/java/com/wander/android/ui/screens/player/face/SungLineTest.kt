package com.wander.android.ui.screens.player.face

import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.ui.screens.player.lyrics.LyricsClock
import com.wander.android.ui.theme.WanderTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The words under the song's name are one way into the lyrics, and only where something times them. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class SungLineTest {
    private val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
    private var clocks = 0
    private var opened = 0

    private fun show(lyrics: LyricsState): List<() -> Boolean> {
        activity.setContent {
            WanderTheme {
                SungLine(
                    lyrics = lyrics,
                    clock = { clocks++; LyricsClock({ 1_500L }, 0L, {}, {}) },
                    wordByWord = true
                ) { opened++ }
            }
        }
        shadowOf(activity.mainLooper).idle()
        val root = checkNotNull(activity.window.decorView.rootForTest()).semanticsOwner.rootSemanticsNode
        return root.andUnder().mapNotNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
    }

    @Test
    fun `a tap on the words opens them all`() {
        show(present(synced = true)).single().invoke()
        assertEquals(1, opened)
    }

    @Test
    fun `words that nothing times leave the place empty, and nothing follows the song for them`() {
        assertTrue(show(present(synced = false)).isEmpty())
        assertTrue(show(LyricsState.Absent).isEmpty())
        assertEquals(0, clocks)
    }

    private fun present(synced: Boolean) = LyricsState.Present(
        LyricsData(
            trackId = "1",
            isSynced = synced,
            lines = if (synced) listOf(LyricLine(1_000L, "Un"), LyricLine(2_000L, "Deux")) else emptyList(),
            plainLyrics = "Un\nDeux"
        )
    )

    private fun View.rootForTest(): RootForTest? = when (this) {
        is RootForTest -> this
        is ViewGroup -> (0 until childCount).firstNotNullOfOrNull { getChildAt(it).rootForTest() }
        else -> null
    }

    private fun SemanticsNode.andUnder(): List<SemanticsNode> = listOf(this) + children.flatMap { it.andUnder() }
}
