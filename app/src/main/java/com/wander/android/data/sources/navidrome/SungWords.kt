package com.wander.android.data.sources.navidrome

import com.wander.android.data.model.LyricWord

/**
 * The words of the lyric [line], each with its place in it, from the cues of its [parts]: the
 * lead's first, then those of anyone singing with them.
 *
 * The light crosses a line once, in reading order, so a second voice's words are only timed where
 * they are sung in the order they are written. Empty when the lead's cues cannot be trusted: the
 * line's timing is then worked out from its text, as for a line that has no cues.
 */
internal fun sungWords(line: String, parts: List<TimedPart>, nextLineMs: Long?): List<LyricWord> {
    val isTaken = BooleanArray(line.length)
    val lead = parts.firstOrNull()?.wordsIn(line, isTaken, nextLineMs).orEmpty()
    if (lead.isEmpty()) return emptyList()
    return parts.drop(1).fold(lead) { words, part ->
        part.wordsIn(line, isTaken, nextLineMs).fold(words, ::withWord)
    }
}

/** [words] and [word] in their written order, or [words] alone where that is not the sung order too. */
private fun withWord(words: List<LyricWord>, word: LyricWord): List<LyricWord> {
    val index = words.count { compareValues(it.at, word.at) < 0 }
    val isInOrder = (index == 0 || words[index - 1].startMs <= word.startMs) &&
        (index == words.size || word.startMs <= words[index].startMs)
    return if (isInOrder) words.take(index) + word + words.drop(index) else words
}

/** This part's words in [line], outside what [isTaken] by others; empty if one is wrong or missing. */
private fun TimedPart.wordsIn(line: String, isTaken: BooleanArray, nextLineMs: Long?): List<LyricWord> {
    // Usually the part is the line itself. Sung by several, it is the line less the others' words,
    // which need not be in one piece.
    val whole = line.freeIndexOf(text.trim(), 0, isTaken)
    val shift = whole - text.indexOfFirst { !it.isWhitespace() }
    var from = 0
    val spans = spans()
    val words = spans.mapNotNull { span ->
        val word = text.substring(span.from, span.to)
        val at = if (whole >= 0) span.from + shift else line.freeIndexOf(word, from, isTaken)
        from = at + word.length
        LyricWord(word, span.startMs, endOf(span, nextLineMs), at).takeIf { at >= 0 }
    }
    if (words.size < spans.size) return emptyList()
    words.forEach { word -> word.at?.let { isTaken.fill(true, it, it + word.text.length) } }
    return words
}

/**
 * When a word is over. The last one of a line often has no end of its own, and servers may fill it
 * in with the start of the next line: across a solo, one word would light up for its whole length.
 */
private fun TimedPart.endOf(span: TimedPart.Span, nextLineMs: Long?): Long {
    val known = span.endMs ?: endMs?.takeIf { it > span.startMs }
    return when {
        known == null -> {
            val sung = span.startMs + WORD_MS + (span.to - span.from) * LETTER_MS
            if (nextLineMs != null && nextLineMs > span.startMs) minOf(sung, nextLineMs) else sung
        }
        known == nextLineMs -> minOf(known, span.startMs + LONGEST_FILLED_MS)
        else -> known
    }
}

private fun String.freeIndexOf(words: String, from: Int, isTaken: BooleanArray): Int {
    var at = indexOf(words, from)
    while (at >= 0 && (at until at + words.length).any { isTaken[it] }) at = indexOf(words, at + 1)
    return at
}

/** A word whose end is only the next line's start is not taken to last longer than this. */
private const val LONGEST_FILLED_MS = 1_500L

/** How long a word with no end takes to sing: the pace `LrcParser` gives lines with no word timing. */
private const val WORD_MS = 200L
private const val LETTER_MS = 45L
