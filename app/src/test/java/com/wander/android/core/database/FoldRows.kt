package com.wander.android.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.wander.android.core.database.entity.TrackEntity
import com.wander.android.data.model.SourceType

/** An in-memory database for the fold tests. */
internal fun foldDatabase(): WanderDatabase =
    Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), WanderDatabase::class.java)
        .allowMainThreadQueries()
        .build()

/** A Daft Punk song row of 5:20, its source read from the id's prefix. */
internal fun foldRow(
    id: String,
    title: String,
    library: Boolean = true,
    liked: Boolean = false,
    downloaded: Boolean = false,
    episode: Boolean = false,
    genre: String? = null,
    durationMs: Long = 320_000,
    artist: String = "Daft Punk"
) = TrackEntity(
    id = id,
    sourceTrackId = id.substringAfter(':'),
    source = SourceType.entries.first { id.startsWith(it.idPrefix) },
    title = title,
    artist = artist,
    album = null,
    albumId = null,
    artistId = null,
    durationMs = durationMs,
    artworkUrl = null,
    streamUri = null,
    trackNumber = null,
    discNumber = null,
    year = null,
    genre = genre,
    bitRateKbps = null,
    format = null,
    isEpisode = episode,
    isLiked = liked,
    isDownloaded = downloaded,
    isLibrary = library
)
