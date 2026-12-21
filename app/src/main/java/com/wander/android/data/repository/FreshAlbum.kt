package com.wander.android.data.repository

import androidx.compose.runtime.Immutable
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack

/** The last album to come into the library: see [HomeShelfRepository.getFreshAlbum]. */
@Immutable
data class FreshAlbum(
    val albumId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    val source: SourceType,
    val addedAt: Long,
    /** Its songs in the album's own order. */
    val tracks: List<UnifiedTrack>
)

/**
 * The album of the newest row of [newest] (newest first), or null when it came in before [since] or
 * in the middle of a bulk import: more than [BULK_ALBUMS] albums within [BULK_WINDOW_MS] of it.
 */
internal fun freshAlbumOf(newest: List<TrackEntity>, since: Long): FreshAlbum? {
    val ofAlbums = newest.filter { !it.isEpisode && !it.album.isNullOrBlank() && !it.albumId.isNullOrBlank() }
    val lead = ofAlbums.firstOrNull()?.takeIf { it.addedTimestamp >= since } ?: return null
    val together = ofAlbums.filter { lead.addedTimestamp - it.addedTimestamp < BULK_WINDOW_MS }
    if (together.distinctBy { it.albumId }.size > BULK_ALBUMS) return null

    val songs = ofAlbums
        .filter { it.albumId == lead.albumId }
        .sortedWith(compareBy({ it.discNumber ?: 1 }, { it.trackNumber ?: Int.MAX_VALUE }))
    val artists = songs.distinctBy { it.artist }
    return FreshAlbum(
        albumId = lead.albumId.orEmpty(),
        title = lead.album.orEmpty(),
        artist = lead.albumArtist?.takeIf { it.isNotBlank() } ?: artists.first().artist,
        artworkUrl = songs.firstNotNullOfOrNull { it.artworkUrl },
        source = lead.source,
        addedAt = lead.addedTimestamp,
        tracks = songs.map(TrackEntity::toUnifiedTrack)
    )
}

private const val BULK_WINDOW_MS = 60 * 60 * 1_000L
private const val BULK_ALBUMS = 8
