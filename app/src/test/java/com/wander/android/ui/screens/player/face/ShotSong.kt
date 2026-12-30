package com.wander.android.ui.screens.player.face

import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricWord
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.Refrain
import com.wander.android.data.model.TrackRelief
import com.wander.android.ui.screens.player.lens.LensSong
import kotlin.math.abs
import kotlin.math.sin

/** The song the player's films play, and how much is known of it. */
internal class ShotSong(
    /** Which of the film tracks lends its cover. */
    val cover: Int,
    val startMs: Long,
    /** Its loudness is known from the start, or arrives a moment after the lens first opens. */
    val isMeasured: Boolean = true,
    val lyrics: LyricsState.Present = ShotLyrics
) {
    val lens = LensSong(SONG_MS, ShotRefrains) { ms ->
        lyrics.lyrics.lines.lastOrNull { it.timestampMs <= ms }?.text?.takeIf { it.isNotEmpty() }
    }
}

private const val SONG_MS = 232_000L
private const val LINE_MS = 2_700L
private const val VERSES = 6
private const val SYLLABLE_MS = 320L

private val ShotRefrains = listOf(Refrain(52_000, 78_000), Refrain(118_000, 146_000), Refrain(186_000, 214_000))

/** Louder in the refrains, quiet at both ends, uneven throughout: what the app measures, a hundred slices. */
internal val ShotShape = TrackRelief(
    levels = List(100) { slice ->
        val ms = slice * SONG_MS / 100
        val base = when {
            slice < 5 || slice > 95 -> 0.45f
            ShotRefrains.any { ms in it.startMs..it.endMs } -> 0.9f
            else -> 0.68f
        }
        base + 0.09f * sin(slice * 1.7f) * abs(sin(slice * 0.61f))
    },
    coveredMs = SONG_MS,
    refrains = ShotRefrains
)

private val ShotLyrics = LyricsState.Present(
    LyricsData(
        trackId = "2",
        isSynced = true,
        lines = listOf(
            "La ville s’endort sous nos fenêtres",
            "On a gardé la lumière",
            "Un peu de rouge sur les toits",
            "Et le silence entre les phares",
            "",
            "Reste encore une minute",
            "Le temps que la nuit se décide",
            "Rouge vif, comme un départ",
            "Rouge vif, et rien ne presse",
            "On rentrera par le canal",
            "Les mains pleines de promesses",
            "La ville s’éveille sans un bruit",
            "On a gardé la lumière",
            "Un peu de rouge sur les toits"
        ).let(::sungOver)
    )
)

/** Lyrics timed by the syllable, as a server can give them: `|` parts the syllables of [lines]. */
internal fun sungBySyllable(startMs: Long, lines: List<String>) = LyricsState.Present(
    LyricsData(
        trackId = "2",
        isSynced = true,
        lines = lines.mapIndexed { i, line ->
            val lineMs = startMs + i * LINE_MS
            var at = 0
            LyricLine(
                timestampMs = lineMs,
                text = line.replace("|", ""),
                words = line.split('|').mapIndexed { beat, syllable ->
                    val sungMs = lineMs + beat * SYLLABLE_MS
                    LyricWord(syllable.trim(), sungMs, sungMs + SYLLABLE_MS, at + syllable.indexOf(syllable.trim()))
                        .also { at += syllable.length }
                }
            )
        }
    )
)

private fun sungOver(verse: List<String>): List<LyricLine> = List(verse.size * VERSES) { i ->
    LyricLine(timestampMs = 5_400L + i * LINE_MS, text = verse[i % verse.size])
}
