package com.wander.android.data.sources.navidrome

/** One singer's part of a line: its text, when it ends if that is known, and its cues in order. */
internal class TimedPart(val text: String, val endMs: Long?, private val cues: List<SubsonicCue>) {

    /** A word or a syllable of [text], without the spaces around it. [endMs] is null when nothing says it. */
    class Span(val from: Int, val to: Int, val startMs: Long, val endMs: Long?)

    /**
     * Where each cue is in [text]; the pauses that are cues of their own are left out. Empty when a
     * cue is out of the text, out of order or misnamed: the others cannot be trusted either.
     */
    fun spans(): List<Span> {
        val charAt = charAtByte(text)
        val spans = cues.indices.mapNotNull { span(it, charAt) }
        val isWhole = spans.size == cues.size &&
            spans.zipWithNext().all { (one, next) -> one.to <= next.from && one.startMs <= next.startMs }
        return if (isWhole) spans.filter { it.to > it.from } else emptyList()
    }

    private fun span(index: Int, charAt: List<Int?>): Span? {
        val cue = cues[index]
        val from = charAt.getOrNull(cue.byteStart)
        // The last byte is part of the cue.
        val to = charAt.getOrNull(cue.byteEnd + 1)
        val word = cue.value.trim()
        val isRight = from != null && to != null && from < to && text.substring(from, to).trim() == word &&
            (cue.end == null || cue.end >= cue.start)
        if (!isRight) return null
        val start = text.indexOf(word, from)
        return Span(start, start + word.length, cue.start, cue.end ?: cues.getOrNull(index + 1)?.start)
    }

    /** For each byte of [text] in UTF-8, the character starting there, or null inside one; then the end. */
    private fun charAtByte(text: String): List<Int?> = buildList {
        var index = 0
        while (index < text.length) {
            val point = text.codePointAt(index)
            add(index)
            repeat(String(Character.toChars(point)).encodeToByteArray().size - 1) { add(null) }
            index += Character.charCount(point)
        }
        add(text.length)
    }
}
