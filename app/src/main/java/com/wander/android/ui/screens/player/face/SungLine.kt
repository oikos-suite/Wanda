package com.wander.android.ui.screens.player.face

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.model.syncType
import com.wander.android.ui.screens.player.lyricLineIndexAt
import com.wander.android.ui.screens.player.lyrics.LyricSheet
import com.wander.android.ui.screens.player.lyrics.LyricsClock
import com.wander.android.ui.screens.player.lyrics.rememberLyricSheet
import com.wander.android.ui.theme.LocalReducedMotion
import com.wander.android.ui.theme.within
import kotlin.math.roundToInt

/**
 * The words being sung, written straight on the page under the song's name, with the next line
 * waiting under them; a tap opens them all. A song whose words nothing times has no such place at
 * all: the cover takes that room, on a spring, once it is known.
 */
@Composable
internal fun SungLine(
    lyrics: LyricsState,
    /** Asked for only where there are words to time: it keeps up with the song all along. */
    clock: @Composable () -> LyricsClock,
    /** False to light a whole line at once, the moment it is sung. */
    wordByWord: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit
) {
    val place = with(LocalDensity.current) { PlaceHeight.toDp() } + UnderTitle
    val isTimed = lyrics.syncType() != LyricsSyncType.NONE
    // From one song to the next, the place stays what it was until the words have been looked for.
    var hasPlace by remember { mutableStateOf(isTimed) }
    if (lyrics != LyricsState.Loading) hasPlace = isTimed
    val room = animateFloatAsState(
        if (hasPlace) 1f else 0f,
        MaterialTheme.motionScheme.defaultSpatialSpec<Float>().within(HALF_A_PIXEL),
        label = "sungLinePlace"
    )
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val whole = place.roundToPx()
                val line = measurable.measure(constraints.copy(minHeight = whole, maxHeight = whole))
                layout(line.width, (whole * room.value.coerceAtLeast(0f)).roundToInt()) { line.place(0, 0) }
            }
            .padding(start = 12.dp, top = UnderTitle, end = 12.dp)
    ) {
        val lines = (lyrics as? LyricsState.Present)?.lyrics?.lines.orEmpty()
        if (lines.isEmpty() || !isTimed) return@BoxWithConstraints
        val inset = 12.dp
        val sheet = rememberLyricSheet(
            lines = lines,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 22.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.2).sp
            ),
            width = constraints.maxWidth - with(LocalDensity.current) { (inset * 2).roundToPx() },
            gap = 0.dp,
            maxRows = 2
        )
        val label = stringResource(R.string.player_lyrics)
        RollingLines(
            sheet = sheet,
            clock = clock(),
            wordByWord = wordByWord,
            modifier = Modifier
                .fillMaxSize()
                .clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClick = onOpen)
                // Read out at every line it would only talk over the song; this says what it opens.
                .semantics { contentDescription = label }
                .padding(horizontal = inset)
        )
    }
}

/** Only drawn again as the light crosses a word: a new line is neither composed nor laid out. */
@Composable
private fun RollingLines(sheet: LyricSheet, clock: LyricsClock, wordByWord: Boolean, modifier: Modifier) {
    val now by rememberUpdatedState(clock)
    val sung = remember(sheet) { derivedStateOf { lyricLineIndexAt(sheet.lines, now.lyricTimeMs()) } }
    val at = rolledTo(sheet.lines, sung)
    val ink = MaterialTheme.colorScheme.onSurface
    Canvas(modifier) {
        drawRollingLines(sheet, at.value, ink) { index ->
            when {
                index < sung.value -> LineLight.Whole
                index > sung.value -> LineLight.ToCome
                wordByWord -> LineLight.Crossing(now.lyricTimeMs())
                else -> LineLight.Whole
            }
        }
    }
}

/** The line at the top, as a fraction between two while the next one takes its place. */
@Composable
private fun rolledTo(lines: List<LyricLine>, sung: State<Int>): State<Float> {
    // Before the first line, that is the one waited for.
    val line = sung.value.coerceAtLeast(0)
    val at = remember(lines) { Animatable(line.toFloat()) }
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val still = LocalReducedMotion.current
    LaunchedEffect(at, line) {
        // Only the next line rolls in. After a jump in the song there is nothing to follow.
        val isNext = line - at.value in 0f..FURTHEST_ROLL
        if (still || !isNext) at.snapTo(line.toFloat()) else at.animateTo(line.toFloat(), spec)
    }
    return at.asState()
}

/** In lines: a little over one, for a line that comes while the last is still settling. */
private const val FURTHEST_ROLL = 1.5f

/** A line and the next in small, or a long line on two rows. */
private val PlaceHeight = 72.sp

/** Between the song's name and the words. */
private val UnderTitle = 18.dp

/** Of that place's height. */
private const val HALF_A_PIXEL = 0.002f
