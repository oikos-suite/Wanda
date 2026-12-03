package com.wander.android.data.repository

import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.Refrain

/**
 * Where a song's refrains are, read from its time-synced lyrics: the run of lines sung again and
 * again. Only what the words show: a song whose lyrics never repeat two lines in a row has no
 * refrain here, rather than one guessed from the sound.
 */
internal object Refrains {

    /** A refrain is at least this many lines, so a lone "oh oh" repeated is not one. */
    private const val MIN_LINES = 2
    private const val MAX_LINES = 8

    /**
     * Every time the refrain is sung in [lines], in song time ([offsetMs] is the track's lyric
     * correction: song time = lyric time + offset), each ending where the next line starts or at
     * [durationMs]. Empty when nothing repeats.
     */
    fun of(lines: List<LyricLine>, offsetMs: Long, durationMs: Long): List<Refrain> {
        val words = lines.map(::normalised)
        val block = refrainBlock(words) ?: return emptyList()
        return sung(words, block).map { (start, length) ->
            val end = lines.getOrNull(start + length)?.timestampMs?.plus(offsetMs) ?: durationMs
            Refrain(
                startMs = (lines[start].timestampMs + offsetMs).coerceAtLeast(0L),
                endMs = end.coerceAtMost(durationMs)
            )
        }
    }

    /**
     * The run of lines that covers the most of the song by being repeated: longest first among
     * equals, since a four-line chorus sung three times also contains a two-line one sung three times.
     */
    private fun refrainBlock(words: List<String?>): List<String>? {
        var best: List<String>? = null
        var bestScore = 0
        for (length in MAX_LINES downTo MIN_LINES) {
            val starts = HashMap<List<String>, MutableList<Int>>()
            for (start in 0..words.size - length) {
                val run = words.subList(start, start + length)
                if (run.all { it != null }) starts.getOrPut(run.filterNotNull()) { mutableListOf() } += start
            }
            for ((run, at) in starts) {
                val times = apart(at, length).size
                val score = run.size * times
                if (times >= 2 && score > bestScore) {
                    best = run
                    bestScore = score
                }
            }
        }
        return best
    }

    /**
     * Each place [block] is sung, as (first line, lines matched): wherever its opening lines come
     * back, followed as far as the rest matches, so a last chorus cut short still counts.
     */
    private fun sung(words: List<String?>, block: List<String>): List<Pair<Int, Int>> {
        val found = mutableListOf<Pair<Int, Int>>()
        var start = 0
        while (start <= words.size - MIN_LINES) {
            val matched = block.indices.takeWhile { words.getOrNull(start + it) == block[it] }.size
            if (matched >= MIN_LINES) {
                found += start to matched
                start += matched
            } else {
                start++
            }
        }
        return found
    }

    /** [starts] that do not overlap one another, taken in order. */
    private fun apart(starts: List<Int>, length: Int): List<Int> {
        val kept = mutableListOf<Int>()
        for (start in starts) if (kept.isEmpty() || start >= kept.last() + length) kept += start
        return kept
    }

    /** The line's words alone, lower case; null for a blank line, which breaks a run. */
    private fun normalised(line: LyricLine): String? = line.text
        .lowercase()
        .replace(NOT_A_WORD, " ")
        .trim()
        .replace(SPACES, " ")
        .takeIf { it.isNotEmpty() }

    private val NOT_A_WORD = Regex("[^\\p{L}\\p{N}]+")
    private val SPACES = Regex("\\s+")
}
