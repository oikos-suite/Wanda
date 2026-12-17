package com.wander.android.core.search

import java.text.Normalizer

/**
 * Text as library search compares it: lower case, accents off, punctuation turned into spaces.
 *
 * So "Beyoncé" is "beyonce", "AC/DC" is "ac dc" and "Guns N' Roses" is "guns n roses", and a
 * query typed without the accent, the slash or the apostrophe still finds them.
 */
internal object SearchText {

    private val combiningMarks = Regex("\\p{Mn}+")
    private val separators = Regex("[^\\p{L}\\p{N}]+")

    fun fold(text: String): String =
        combiningMarks.replace(Normalizer.normalize(text, Normalizer.Form.NFD), "")
            .lowercase()
            // Letters NFD does not split: written as two in every keyboard's spelling of them.
            .replace("ß", "ss").replace("æ", "ae").replace("œ", "oe").replace("ø", "o").replace("ł", "l")
            .replace(separators, " ")
            .trim()

    /** How many typos a query word of this length is forgiven: none under four letters. */
    fun typosAllowed(word: String): Int = when {
        word.length < MIN_FUZZY_LENGTH -> 0
        word.length < TWO_TYPO_LENGTH -> 1
        else -> 2
    }

    private const val MIN_FUZZY_LENGTH = 4
    private const val TWO_TYPO_LENGTH = 8
}

/**
 * The rows of an edit-distance table, kept between words so measuring a whole library allocates
 * them once per search rather than once per word.
 */
internal class EditScratch {
    private var before = IntArray(INITIAL)
    private var previous = IntArray(INITIAL)
    private var current = IntArray(INITIAL)

    /**
     * Whether [a] and `text[from until to]` are within [limit] single-letter edits (insert, delete,
     * substitute, or swap two neighbours). Stops as soon as a row is past [limit], so a far word
     * costs a few cells rather than the whole table.
     */
    fun withinEdits(a: String, text: String, from: Int, to: Int, limit: Int): Boolean {
        val length = to - from
        if (previous.size <= length) grow(length + 1)
        for (j in 0..length) {
            before[j] = j
            previous[j] = j
        }
        var within = kotlin.math.abs(a.length - length) <= limit
        var i = 1
        while (within && i <= a.length) {
            current[0] = i
            var best = i
            for (j in 1..length) {
                val cost = if (a[i - 1] == text[from + j - 1]) 0 else 1
                var cell = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + cost)
                if (i > 1 && j > 1 && swapped(a, i, text, from + j)) cell = minOf(cell, before[j - 2] + 1)
                current[j] = cell
                if (cell < best) best = cell
            }
            within = best <= limit
            val spare = before
            before = previous
            previous = current
            current = spare
            i++
        }
        return within && previous[length] <= limit
    }

    /** Whether the two letters of [a] ending at [i] are those of [text] ending at [end], swapped. */
    private fun swapped(a: String, i: Int, text: String, end: Int): Boolean =
        a[i - 1] == text[end - 2] && a[i - 2] == text[end - 1]

    /** [withinEdits] over the whole of [b]. */
    fun withinEdits(a: String, b: String, limit: Int): Boolean = withinEdits(a, b, 0, b.length, limit)

    private fun grow(size: Int) {
        before = IntArray(size)
        previous = IntArray(size)
        current = IntArray(size)
    }

    private companion object {
        const val INITIAL = 32
    }
}
