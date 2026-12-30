package com.wander.android.ui.screens.player.lyrics

import java.lang.Character.UnicodeScript

/**
 * For each of [words] in [text], the whole word it is written in. Lyrics timed by the syllable have
 * several to a word, and a word is lifted in one piece: a syllable alone would break it apart.
 *
 * Chinese and Japanese put no spaces between words, so there each stays a piece of its own.
 */
internal fun writtenWords(text: String, words: List<PlacedWord>): List<PlacedWord> {
    val written = ArrayList<PlacedWord>(words.size)
    var first = 0
    while (first < words.size) {
        var last = first
        while (last + 1 < words.size && text.isOneWordAcross(words[last], words[last + 1])) last++
        val syllables = words.subList(first, last + 1)
        val whole = PlacedWord(
            start = words[first].start,
            end = words[last].end,
            fromMs = words[first].fromMs,
            toMs = syllables.maxOf { it.toMs }
        )
        repeat(syllables.size) { written += whole }
        first = last + 1
    }
    return written
}

private fun String.isOneWordAcross(one: PlacedWord, next: PlacedWord): Boolean =
    one.end == next.start && !standsAlone(codePointBefore(one.end)) && !standsAlone(codePointAt(next.start))

private fun standsAlone(letter: Int): Boolean = when (UnicodeScript.of(letter)) {
    UnicodeScript.HAN, UnicodeScript.HIRAGANA, UnicodeScript.KATAKANA -> true
    else -> false
}
