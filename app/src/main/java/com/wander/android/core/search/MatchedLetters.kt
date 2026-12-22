package com.wander.android.core.search

/**
 * The stretches of [text] that [query] matched, to be lit in a result: each word of the query where
 * it starts a word, or else anywhere inside one. Nothing for a word found only through a typo, or in
 * another field.
 */
internal fun matchedLetters(text: String, query: String): List<IntRange> {
    val folded = StringBuilder(text.length)
    // For every folded letter, the letter of [text] it came from: "ß" folds to two, an accent to none.
    val origins = ArrayList<Int>(text.length)
    text.forEachIndexed { index, letter ->
        SearchText.fold(letter.toString()).ifEmpty { " " }.forEach {
            folded.append(it)
            origins += index
        }
    }
    val spaced = " $folded"
    return SearchQuery(query).words
        .mapNotNull { word ->
            val at = spaced.indexOf(" $word").takeIf { it >= 0 } ?: folded.indexOf(word).takeIf { it >= 0 }
            at?.let { origins[it]..origins[it + word.length - 1] }
        }
        .distinct()
}
