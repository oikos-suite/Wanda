package com.wander.android.data.sources.navidrome

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** `getLyrics.view`: the classic answer, one text field. */
@Serializable
data class SubsonicLyrics(
    val artist: String? = null,
    val title: String? = null,
    val value: String? = null
)

/** `getLyricsBySongId.view`, of the OpenSubsonic `songLyrics` extension. */
@Serializable
data class SubsonicLyricsList(
    val structuredLyrics: List<SubsonicStructuredLyrics>? = null
)

/** One set of lyrics for a song. [kind] and [cueLine] only come with version 2, when asked for. */
@Serializable
data class SubsonicStructuredLyrics(
    val lang: String? = null,
    val synced: Boolean = false,
    val line: List<SubsonicLyricsLine>? = null,
    /** Milliseconds to take off every time given here: positive means sooner. */
    val offset: Long? = null,
    /** `main`, `translation` or `pronunciation`; main when absent. */
    val kind: String? = null,
    /** [SubsonicCueLine]s, read one by one so that a wrong one costs its own line only. */
    val cueLine: JsonElement? = null
)

/** Times are in milliseconds. */
@Serializable
data class SubsonicLyricsLine(
    val start: Long? = null,
    val end: Long? = null,
    val value: String
)

/**
 * The word timing of line [index], or of one singer's part of it: a line sung by several has one
 * of these for each, the lead first, and [value] is then that singer's words alone.
 */
@Serializable
internal data class SubsonicCueLine(
    val index: Int,
    val value: String,
    val end: Long? = null,
    /** [SubsonicCue]s. */
    val cue: JsonElement? = null
)

/** A word or a syllable, at bytes [byteStart] to [byteEnd] inclusive of its cue line's UTF-8 text. */
@Serializable
internal data class SubsonicCue(
    val start: Long,
    val end: Long? = null,
    val value: String,
    val byteStart: Int,
    val byteEnd: Int
)
