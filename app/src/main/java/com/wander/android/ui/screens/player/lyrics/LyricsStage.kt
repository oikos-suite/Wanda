package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.model.syncType
import com.wander.android.ui.components.rememberPagePull
import com.wander.android.ui.components.rememberRubberBandOverscroll
import com.wander.android.ui.screens.player.CenteredNotice
import com.wander.android.ui.screens.player.describe
import com.wander.android.ui.screens.player.lyricLineIndexAt
import com.wander.android.ui.theme.CoverLights

/**
 * The player turned into its lyrics: the cover shrinks to the corner, and its colours light the
 * room the words are read in. Everything moves with [opening], under the back swipe too.
 */
@Composable
internal fun LyricsStage(
    opening: LyricsOpening,
    song: LyricsSong,
    lyrics: LyricsState,
    lights: CoverLights,
    clock: LyricsClock,
    transport: LyricsTransport,
    wordByWord: Boolean,
    modifier: Modifier = Modifier
) {
    var isStatic by remember(lyrics) { mutableStateOf(false) }
    var isTuning by remember { mutableStateOf(false) }
    val bar = remember { BarPresence() }
    bar.Rest(stays = !transport.isPlaying || isTuning)
    val data = (lyrics as? LyricsState.Present)?.lyrics
    val isTimed = lyrics.syncType() != LyricsSyncType.NONE
    val lines = data?.lines.orEmpty()
    val now by rememberUpdatedState(clock)
    val lyricTimeMs = { now.positionMs() - now.offsetMs + VOICE_LEAD_MS }
    val sung = remember(lines) { derivedStateOf { lyricLineIndexAt(lines, lyricTimeMs()) } }
    val roll = rememberLyricsRoll(
        sung = remember(sung) { derivedStateOf { sung.value.coerceAtLeast(0) } },
        isSeen = { opening.amount > SEEN_FROM },
        onLand = { line -> now.onSeek((lines[line].timestampMs + now.offsetMs).coerceAtLeast(0L)) }
    )

    OnLight(lights.ground) {
        Box(modifier.fillMaxSize().stirs(bar)) {
            // The light turns with the line even while the words are read as a block.
            CoverLight(lights, line = roll.line, opening, Modifier.fillMaxSize())
            val words = Modifier.fillMaxSize().dissolvingEdges(isTuning && isTimed)
            when {
                data == null -> Notice(lyrics, opening)
                isTimed && !isStatic -> LyricLines(lines, roll, opening, sung, lyricTimeMs, wordByWord, words)
                else -> LyricsBlock(data, opening, words)
            }
            ShrinkingCover(song.artworkUrl, transport.isPlaying, opening)
            LyricsHeader(
                song = song,
                opening = opening,
                modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(TopAndSides))
            )
            LyricsBar(
                transport = transport,
                timing = LyricsTiming(
                    isStatic = isStatic,
                    syncType = lyrics.syncType(),
                    offsetMs = clock.offsetMs,
                    onStatic = { isStatic = it },
                    onAdjust = clock.onAdjustOffset
                ).takeIf { isTimed },
                isTuning = isTuning,
                onTune = { isTuning = it },
                bar = bar,
                opening = opening,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            )
        }
    }
}

/** The words dissolve under the header and over the controls, which reach higher while [isTuning]. */
@Composable
private fun Modifier.dissolvingEdges(isTuning: Boolean): Modifier {
    val headerEnds = with(LocalDensity.current) {
        WindowInsets.safeDrawing.getTop(this) + (HeaderTop + ThumbSize).toPx()
    }
    val raised = animateFloatAsState(
        targetValue = if (isTuning) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "lyricsFoot"
    )
    return dissolveEdges(headerEnds, raised = { raised.value })
}

/** The words as a sheet to read at one's own pace: lyrics with no timing, or with it set aside. */
@Composable
private fun LyricsBlock(data: LyricsData, opening: LyricsOpening, modifier: Modifier = Modifier) {
    val plain = data.plainLyrics?.takeIf { it.isNotBlank() }
        ?: data.lines.joinToString("\n") { it.text }.takeIf { it.isNotBlank() }
    if (plain == null) {
        Notice(LyricsState.Absent, opening)
        return
    }
    Box(
        modifier
            .appearing(opening)
            .nestedScroll(rememberPagePull(opening))
            .verticalScroll(rememberScrollState(), overscrollEffect = rememberRubberBandOverscroll())
            .windowInsetsPadding(WindowInsets.safeDrawing.only(TopAndSides))
    ) {
        Text(
            text = plain,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 28.dp, end = 28.dp, top = BlockTop, bottom = BlockFoot)
        )
    }
}

@Composable
private fun Notice(lyrics: LyricsState, opening: LyricsOpening) =
    CenteredNotice(lyrics.describe(), Modifier.appearing(opening).padding(horizontal = 40.dp))

private fun Modifier.appearing(opening: LyricsOpening) = graphicsLayer {
    alpha = (opening.amount * 2f - 1f).coerceIn(0f, 1f)
}

private val TopAndSides = WindowInsetsSides.Top + WindowInsetsSides.Horizontal

/** Clear of the header at the top, and of the bar at the foot. */
private val BlockTop = 148.dp
private val BlockFoot = 220.dp

/** A line lights on the singer's attack rather than just after it. */
private const val VOICE_LEAD_MS = 120L
private const val SEEN_FROM = 0.3f
