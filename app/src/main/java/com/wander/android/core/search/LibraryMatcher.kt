package com.wander.android.core.search

/**
 * One searchable field of a row, folded once when the index is built rather than per keystroke.
 *
 * Only the folded text is kept, and words are found by scanning it, not split into lists: the
 * index holds every track of the library, and three strings a field would triple what it weighs.
 * [fold] is [SearchText.fold] unless the caller keeps the folds of an earlier build to reuse.
 */
internal class SearchField(text: String?, val weight: Int, fold: (String) -> String = SearchText::fold) {
    val folded: String = fold(text.orEmpty())

    /** Whether [word] is one of this field's words. */
    fun hasWord(word: String): Boolean = anyWordStart { start ->
        folded.startsWith(word, start) && (start + word.length == folded.length || folded[start + word.length] == ' ')
    }

    /** Whether one of this field's words starts with [word]. */
    fun hasWordStartingWith(word: String): Boolean = anyWordStart { folded.startsWith(word, it) }

    /** Whether [word] is in this field once its spaces are taken out: "acdc" in "ac dc". */
    fun hasJoined(word: String): Boolean {
        for (start in folded.indices) if (joinedAt(start, word)) return true
        return false
    }

    /**
     * Whether some word of this field is within [typos] edits of [word]. Only words starting with
     * the query word's first or second letter are measured: a typo in the very first letter is
     * rare, two neighbours swapped is not, and this spares the measuring for nearly every word.
     */
    fun hasNear(word: String, typos: Int, scratch: EditScratch): Boolean = anyWordStart { start ->
        val end = folded.indexOf(' ', start).let { if (it < 0) folded.length else it }
        val first = folded[start]
        (first == word[0] || first == word[1]) &&
            kotlin.math.abs(end - start - word.length) <= typos &&
            scratch.withinEdits(word, folded, start, end, typos)
    }

    private inline fun anyWordStart(test: (Int) -> Boolean): Boolean {
        for (i in folded.indices) {
            if (isWordStart(i) && test(i)) return true
        }
        return false
    }

    private fun isWordStart(i: Int): Boolean = folded[i] != ' ' && (i == 0 || folded[i - 1] == ' ')

    private fun joinedAt(start: Int, word: String): Boolean {
        var i = start
        var matched = folded[start] != ' '
        for (c in word) {
            if (!matched) break
            while (i < folded.length && folded[i] == ' ') i++
            matched = i < folded.length && folded[i] == c
            i++
        }
        return matched
    }
}

/** A row of the library as search sees it: its id and the fields a query may match. */
internal class SearchEntry(val id: String, val rank: Int, val fields: List<SearchField>) {
    /** The first field is the row's own name (a track's or an album's title). */
    val name: SearchField get() = fields.first()
}

/** A query, folded once for every row it is compared with. */
internal class SearchQuery(text: String) {
    val folded: String = SearchText.fold(text)
    val words: List<String> = folded.split(' ').filter(String::isNotEmpty)
    val isEmpty: Boolean get() = words.isEmpty()
}

/**
 * How well a row answers a query, or null when it does not.
 *
 * Every word of the query must be found, but each may be found in a different field, so "daft one
 * more" finds "One More Time" by Daft Punk. A word is found, best first, as a whole word, as the
 * start of one, inside the field with its spaces taken out, inside a word, or, only when it is
 * found none of those ways anywhere in the row, as a word a typo or two away ("radiohed").
 * Each find is worth its kind times its field's weight, and a row whose name is the query itself,
 * or starts with it, is lifted above rows that only mention it.
 */
internal object LibraryMatcher {

    fun score(entry: SearchEntry, query: SearchQuery, scratch: EditScratch = EditScratch()): Int? {
        var total = 0
        for (word in query.words) {
            total += best(entry, word, scratch) ?: return null
        }
        val name = entry.name.folded
        total += when {
            name == query.folded -> WHOLE_NAME
            name.startsWith(query.folded) -> NAME_START
            else -> 0
        }
        return total.takeIf { !query.isEmpty }
    }

    private fun best(entry: SearchEntry, word: String, scratch: EditScratch): Int? {
        var best = 0
        for (field in entry.fields) {
            val kind = when {
                field.hasWord(word) -> WORD
                field.hasWordStartingWith(word) -> PREFIX
                field.folded.contains(word) -> INSIDE
                field.hasJoined(word) -> JOINED
                else -> 0
            }
            best = maxOf(best, kind * field.weight)
        }
        val typos = SearchText.typosAllowed(word)
        if (best == 0 && typos > 0) {
            for (field in entry.fields) {
                if (field.hasNear(word, typos, scratch)) best = maxOf(best, TYPO * field.weight)
            }
        }
        return best.takeIf { it > 0 }
    }

    /** The best [limit] matches for [query] in [entries], best first; ties go to the higher rank. */
    fun search(entries: List<SearchEntry>, query: SearchQuery, limit: Int): List<String> {
        if (query.isEmpty) return emptyList()
        val scratch = EditScratch()
        return entries.asSequence()
            .mapNotNull { entry -> score(entry, query, scratch)?.let { entry to it } }
            .sortedWith(compareByDescending<Pair<SearchEntry, Int>> { it.second }.thenByDescending { it.first.rank })
            .take(limit)
            .map { it.first.id }
            .toList()
    }

    private const val WORD = 4
    private const val PREFIX = 3
    private const val JOINED = 2
    private const val INSIDE = 1
    private const val TYPO = 1
    private const val WHOLE_NAME = 40
    private const val NAME_START = 15

    /** Weights of a name, a credit and a record, in that order. */
    const val NAME_WEIGHT = 3
    const val CREDIT_WEIGHT = 2
    const val RECORD_WEIGHT = 1
}
