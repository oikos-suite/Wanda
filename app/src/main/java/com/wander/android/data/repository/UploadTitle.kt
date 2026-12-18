package com.wander.android.data.repository

import com.wander.android.data.model.UnifiedTrack

/**
 * How a lyric video or a music video names the song it carries.
 *
 * These uploads are where a library fills up with copies: "One More Time (Lyrics)" by a lyrics
 * channel, "Daft Punk - One More Time (Official Video)" with the channel as artist. Their length
 * is the video's, so the three-second test that keeps a live take apart from the studio cut also
 * keeps them apart from the song they are. Recognising one is what lets the library fold it into
 * the clean row without loosening the matcher everywhere else.
 *
 * Wanda only: Agro's `norm.rs` keys stay as they are, because nothing here changes how a title is
 * normalised, only which rows the Library shows.
 */
internal object UploadTitle {

    /** One marker each, read from folded text, so brackets, dashes and case are already gone. */
    private val RELEASE_TERMS = listOf(
        """official\s+(hd\s+|4k\s+)?(music\s+|lyrics?\s+)?(video|audio|visuali[sz]er)""",
        """lyrics?(\s+video)?""",
        "visuali[sz]er",
        "mv"
    )

    private val RELEASE_NOISE = Regex("""\b(${RELEASE_TERMS.joinToString("|")})\b""")

    /** " - ", " – " or " — " between the uploader's guess at the artist and the song. */
    private val ARTIST_SEPARATOR = Regex("""\s[-–—]\s""")

    /**
     * Whether [title] says it is a video, lyric video or audio upload of a song. A title that is
     * nothing but such a marker ("Lyrics", a song of that name) is a song, not an upload.
     */
    fun isUpload(title: String): Boolean {
        val folded = TrackNormalizer.fold(title)
        return RELEASE_NOISE.containsMatchIn(folded) && withoutNoise(title).isNotBlank()
    }

    /**
     * The recording keys [track] may stand for: its own, the same with every upload marker taken
     * out, and, for an upload titled "Artist - Song", the key of that artist's song.
     */
    fun keysOf(track: UnifiedTrack): Set<TrackNormalizer.RecordingKey> {
        val own = TrackNormalizer.keyOf(track)
        if (!isUpload(track.title)) return setOf(own)
        val cleaned = TrackNormalizer.keyOf(track.copy(title = withoutNoise(track.title)))
        val named = track.title.split(ARTIST_SEPARATOR, limit = 2)
            .map(::withoutNoise)
            .takeIf { parts -> parts.size == 2 && parts.none(String::isBlank) }
            ?.let { (artist, title) -> TrackNormalizer.keyOf(track.copy(artist = artist, title = title)) }
        return setOfNotNull(own, cleaned, named)
    }

    /** [value] folded, with every upload marker taken out. */
    private fun withoutNoise(value: String): String =
        RELEASE_NOISE.replace(TrackNormalizer.fold(value), " ").trim()
}
