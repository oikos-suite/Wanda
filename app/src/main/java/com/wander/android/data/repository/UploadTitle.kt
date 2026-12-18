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

    private val RELEASE_NOISE = Regex(
        """\b(official\s+(music\s+)?(video|audio)|lyrics?(\s+video)?|visuali[sz]er|mv)\b"""
    )

    /** " - ", " – " or " — " between the uploader's guess at the artist and the song. */
    private val ARTIST_SEPARATOR = Regex("""\s[-–—]\s""")

    /** Whether [title] says it is a video, lyric video or audio upload of a song. */
    fun isUpload(title: String): Boolean = RELEASE_NOISE.containsMatchIn(TrackNormalizer.fold(title))

    /**
     * The recording keys [track] may stand for: its own, and, for an upload titled
     * "Artist - Song", the key of that artist's song.
     */
    fun keysOf(track: UnifiedTrack): Set<TrackNormalizer.RecordingKey> {
        val own = TrackNormalizer.keyOf(track)
        val parts = track.title.split(ARTIST_SEPARATOR, limit = 2)
        val named = parts.takeIf { isUpload(track.title) && it.size == 2 && it.none(String::isBlank) }
            ?.let { (artist, title) -> TrackNormalizer.keyOf(track.copy(artist = artist, title = title)) }
        return setOfNotNull(own, named)
    }
}
