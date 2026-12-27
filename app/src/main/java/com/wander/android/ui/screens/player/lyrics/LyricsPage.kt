package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.model.syncType
import com.wander.android.ui.components.rememberPagePull
import com.wander.android.ui.components.rememberRubberBandOverscroll
import com.wander.android.ui.screens.player.CenteredNotice
import com.wander.android.ui.screens.player.describe
import com.wander.android.ui.screens.player.face.PlayerFaces
import com.wander.android.ui.screens.player.face.dissolvingEdges
import com.wander.android.ui.screens.player.lyricLineIndexAt

/**
 * The words in the cover's place, over controls that never move, in the light of the cover's own
 * colours. The line being sung also turns that light: see [PlayerFaces.litLine].
 */
@Composable
internal fun LyricsPage(
    faces: PlayerFaces,
    lyrics: LyricsState,
    reading: LyricsReading,
    clock: LyricsClock,
    wordByWord: Boolean,
    modifier: Modifier = Modifier
) {
    val data = (lyrics as? LyricsState.Present)?.lyrics
    val isTimed = lyrics.syncType() != LyricsSyncType.NONE
    val lines = data?.lines.orEmpty()
    val now by rememberUpdatedState(clock)
    val lyricTimeMs = { now.positionMs() - now.offsetMs + VOICE_LEAD_MS }
    val sung = remember(lines) { derivedStateOf { lyricLineIndexAt(lines, lyricTimeMs()) } }
    val roll = rememberLyricsRoll(
        sung = remember(sung) { derivedStateOf { sung.value.coerceAtLeast(0) } },
        isSeen = { faces.lyrics > SEEN_FROM },
        onLand = { line -> now.onSeek((lines[line].timestampMs + now.offsetMs).coerceAtLeast(0L)) }
    )
    // The light turns with the line even while the words are read as a block.
    LaunchedEffect(roll.line) { faces.litLine = roll.line }

    // The words make room for the timing's controls by dissolving higher, not by moving.
    val raised = animateFloatAsState(
        targetValue = if (isTimed && reading.isTuning) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "lyricsFoot"
    )
    Box(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))) {
        val words = Modifier.fillMaxSize().dissolvingEdges(top = TopFade) { lerp(FootFade, TuningHeight, raised.value) }
        when {
            data == null -> Notice(lyrics)
            isTimed && !reading.isStatic -> LyricLines(lines, roll, faces, sung, lyricTimeMs, wordByWord, words)
            else -> LyricsBlock(data, faces, words)
        }
        if (isTimed) {
            LyricsTuning(reading, lyrics.syncType(), clock, Modifier.align(Alignment.BottomCenter))
        }
    }
}

/** The words as a sheet to read at one's own pace: lyrics with no timing, or with it set aside. */
@Composable
private fun LyricsBlock(data: LyricsData, faces: PlayerFaces, modifier: Modifier = Modifier) {
    val plain = data.plainLyrics?.takeIf { it.isNotBlank() }
        ?: data.lines.joinToString("\n") { it.text }.takeIf { it.isNotBlank() }
    if (plain == null) {
        Notice(LyricsState.Absent)
        return
    }
    Box(
        modifier
            .nestedScroll(rememberPagePull(faces))
            .verticalScroll(rememberScrollState(), overscrollEffect = rememberRubberBandOverscroll())
    ) {
        Text(
            text = plain,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = TopFade, bottom = TuningHeight)
        )
    }
}

@Composable
private fun Notice(lyrics: LyricsState) = CenteredNotice(lyrics.describe(), Modifier.padding(horizontal = 40.dp))

private val TopFade = 24.dp
private val FootFade = 40.dp

/** How high the timing's controls stand. */
private val TuningHeight = 200.dp

/** A line lights on the singer's attack rather than just after it. */
private const val VOICE_LEAD_MS = 120L
private const val SEEN_FROM = 0.3f
