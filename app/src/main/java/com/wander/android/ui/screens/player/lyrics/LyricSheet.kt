package com.wander.android.ui.screens.player.lyrics

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.wander.android.R
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricWord
import com.wander.android.data.repository.LrcParser
import kotlin.math.abs
import kotlin.math.floor

/**
 * The timed lines laid out one under the other, each the first time it is asked for: a song has far
 * more lines than a screen, and only the ones near the playhead are ever looked at.
 */
@Stable
internal class LyricSheet(
    val lines: List<LyricLine>,
    private val measurer: TextMeasurer,
    private val style: TextStyle,
    private val width: Int,
    private val gap: Float,
    /** What stands for a line with no words, where the music plays on alone. */
    private val rest: String
) {
    private val laidOut = arrayOfNulls<LaidOutLine>(lines.size)

    fun line(index: Int): LaidOutLine = laidOut[index] ?: lay(index).also { laidOut[index] = it }

    private fun lay(index: Int): LaidOutLine {
        val line = lines[index]
        val text = line.text.trim().ifEmpty { rest }
        val words = LrcParser.resolveWords(line, lines.getOrNull(index + 1)?.timestampMs)
        return LaidOutLine(
            text = measurer.measure(text, style, constraints = Constraints(maxWidth = width)),
            words = placeWords(text, words)
        )
    }

    /** From the middle of line [from] to the middle of line [to], down the page. */
    fun between(from: Int, to: Int): Float {
        var y = 0f
        for (i in minOf(from, to) until maxOf(from, to)) y += (line(i).height + line(i + 1).height) / 2f + gap
        return if (to < from) -y else y
    }

    /** How far under the middle of the page line [index] is, with the page at [at] in lines. */
    fun offset(index: Int, at: Float): Float {
        val first = floor(at).toInt().coerceIn(lines.indices)
        val next = (first + 1).coerceAtMost(lines.lastIndex)
        return between(first, index) - between(first, next) * (at - first)
    }

    /** The place reached from [at] by dragging the page up by [distance]. */
    fun dragged(at: Float, distance: Float): Float {
        val here = floor(at).toInt().coerceIn(0, (lines.lastIndex - 1).coerceAtLeast(0))
        if (lines.size < 2) return 0f
        return (at + distance / between(here, here + 1)).coerceIn(-EDGE_GIVE, lines.lastIndex + EDGE_GIVE)
    }

    /** The line [distance] under the middle of the page, if there is one there. */
    fun lineAt(distance: Float, at: Float): Int? = lines.indices
        .filter { it - at in -REACH..REACH }
        .firstOrNull { abs(offset(it, at) - distance) <= (line(it).height + gap) / 2f }

    companion object {
        /** How many lines each side of the playhead can be on screen. */
        const val REACH = 7f
        private const val EDGE_GIVE = 0.3f
    }
}

/** [lines] laid out [width] pixels wide. */
@Composable
internal fun rememberLyricSheet(lines: List<LyricLine>, style: TextStyle, width: Int, gap: Dp): LyricSheet {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val rest = stringResource(R.string.lyrics_rest)
    val density = LocalDensity.current
    return remember(lines, measurer, style, rest, density, width, gap) {
        LyricSheet(lines, measurer, style, width, with(density) { gap.toPx() }, rest)
    }
}

/** A line's words as drawn, with where each one starts and ends in its text and in time. */
@Stable
internal class LaidOutLine(val text: TextLayoutResult, val words: List<PlacedWord>) {
    val height: Int get() = text.size.height

    /** The whole word each of [words] is in, itself unless they are syllables. */
    val written: List<PlacedWord> = writtenWords(text.layoutInput.text.text, words)
}

internal class PlacedWord(val start: Int, val end: Int, val fromMs: Long, val toMs: Long)

/**
 * Puts [words] in their place in [text], each where it says it is or else found in order. One that
 * isn't there as written is left out, and simply not swept.
 */
internal fun placeWords(text: String, words: List<LyricWord>): List<PlacedWord> {
    var from = 0
    return words.mapNotNull { word ->
        if (word.text.isEmpty()) return@mapNotNull null
        val start = word.at?.takeIf { text.startsWith(word.text, it) }
            ?: text.indexOf(word.text, from).takeIf { it >= 0 }
            ?: return@mapNotNull null
        from = start + word.text.length
        PlacedWord(start, from, word.startMs, word.endMs)
    }
}

/**
 * How far the voice has got in a line: the word or syllable it is on and how much of it is sung,
 * and the same of the whole word that one is in. Between two words it rests at the end of the first.
 */
internal class Sung(val word: PlacedWord, val amount: Float, val whole: PlacedWord, val wholeAmount: Float)

internal fun LaidOutLine.sungAt(timeMs: Long): Sung? {
    val index = words.indexOfLast { it.fromMs <= timeMs }
    if (index < 0) return null
    val word = words[index]
    val whole = written[index]
    return Sung(word, word.sungBy(timeMs), whole, whole.sungBy(timeMs))
}

/** How much of a word is sung at [timeMs], from 0 to 1. */
private fun PlacedWord.sungBy(timeMs: Long): Float =
    ((timeMs - fromMs) / (toMs - fromMs).coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
