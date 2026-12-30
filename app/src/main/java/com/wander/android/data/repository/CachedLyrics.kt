package com.wander.android.data.repository

import com.wander.android.core.database.entity.TrackLyricsEntity
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsSyncType
import kotlinx.serialization.json.Json

/**
 * The row that keeps these lyrics, which their own source gave. [wordsAsked] is whether it was one
 * that times words.
 */
internal fun LyricsData.toCacheRow(wordsAsked: Boolean) = TrackLyricsEntity(
    trackId = trackId,
    plainLyrics = plainLyrics ?: lines.joinToString("\n") { it.text },
    // Kept as LRC so the cached copy still scrolls in time, as the first one did.
    syncedLyrics = if (isSynced) LrcFormatter.format(lines) else null,
    source = source ?: "Native",
    timedLines = if (syncType == LyricsSyncType.WORD_SYNCED) Json.encodeToString(lines) else null,
    wordsAsked = wordsAsked
)

/** The lyrics this row keeps for [trackId], or null when it only remembers that there are none. */
internal fun TrackLyricsEntity.toLyrics(trackId: String): LyricsData? {
    val synced = syncedLyrics?.takeIf { it.isNotBlank() }
    if (synced == null && plainLyrics.isBlank()) return null
    return LyricsData(
        trackId = trackId,
        isSynced = synced != null,
        plainLyrics = plainLyrics,
        lines = timedLines?.let { Json.decodeFromString<List<LyricLine>>(it) }
            ?: synced?.let(LrcParser::parse).orEmpty(),
        source = source
    )
}
