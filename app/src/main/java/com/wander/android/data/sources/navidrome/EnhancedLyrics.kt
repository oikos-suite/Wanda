package com.wander.android.data.sources.navidrome

import com.wander.android.core.network.HttpClientFactory
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

/**
 * What a server speaking version 2 of `songLyrics` answers, read as lyrics: the words as they are
 * sung, never a translation or a pronunciation guide, with the time of each word where the server
 * knows it. A line without word timing, or whose timing makes no sense, is kept with its text and
 * its own time. Null when there are no lyrics.
 */
internal fun enhancedLyrics(
    trackId: String,
    entries: List<SubsonicStructuredLyrics>,
    source: String
): LyricsData? {
    val lyrics = mainLyrics(entries) ?: return null
    val lines = lyrics.line.orEmpty()
    val offset = lyrics.offset ?: 0L
    val cueLines = if (lyrics.synced) lyrics.cueLines().groupBy { it.index } else emptyMap()
    return LyricsData(
        trackId = trackId,
        isSynced = lyrics.synced,
        lines = lines.mapIndexed { index, line ->
            val text = line.value.trim()
            val singers = cueLines[index].orEmpty().map { TimedPart(it.value, it.end ?: line.end, it.cues()) }
            val words = sungWords(text, singers, nextLineMs = lines.getOrNull(index + 1)?.start)
            LyricLine(
                timestampMs = ((line.start ?: 0L) - offset).coerceAtLeast(0L),
                text = text,
                words = words.map { it.copy(startMs = it.startMs - offset, endMs = it.endMs - offset) }
            )
        },
        source = source
    )
}

/**
 * The first main entry, as before there were kinds — or the one in the same language that times
 * more: a song can have its words both timed and untimed.
 */
private fun mainLyrics(entries: List<SubsonicStructuredLyrics>): SubsonicStructuredLyrics? {
    val main = entries.filter { !it.line.isNullOrEmpty() && (it.kind.isNullOrBlank() || it.kind == MAIN) }
    val language = main.firstOrNull()?.lang
    return main.filter { it.lang == language }.maxByOrNull {
        when {
            !it.synced -> 0
            (it.cueLine as? JsonArray).isNullOrEmpty() -> 1
            else -> 2
        }
    }
}

private fun SubsonicStructuredLyrics.cueLines(): List<SubsonicCueLine> =
    (cueLine as? JsonArray).orEmpty().mapNotNull { it.readOrNull(SubsonicCueLine.serializer()) }

/** Every cue of the line, or none of them if one is not as the specification has it. */
private fun SubsonicCueLine.cues(): List<SubsonicCue> =
    cue?.readOrNull(ListSerializer(SubsonicCue.serializer())).orEmpty()

private fun <T> JsonElement.readOrNull(shape: DeserializationStrategy<T>): T? =
    try {
        HttpClientFactory.jsonConfig.decodeFromJsonElement(shape, this)
    } catch (_: SerializationException) {
        null
    }

private const val MAIN = "main"
