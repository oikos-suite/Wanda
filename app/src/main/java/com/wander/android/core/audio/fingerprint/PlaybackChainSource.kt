package com.wander.android.core.audio.fingerprint

import android.media.MediaDataSource
import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import com.wander.android.core.cache.AudioCacheManager
import com.wander.android.core.playback.streamCacheKey
import com.wander.android.data.sources.StreamInfo
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Opens a streamed track for analysis through the same data chain that plays it.
 *
 * The indexer used to hand the stream URL and its headers straight to `MediaExtractor`. That
 * skipped everything the player puts between the network and the decoder, and two of those things
 * decide what the bytes *are*: a Deezer stream is Blowfish-encrypted on every third chunk and only
 * [com.wander.android.core.playback.DeezerDecryptingDataSource] turns it back into audio, so the
 * extractor was fed ciphertext. Most of it still decoded — two chunks in three are plain — into a
 * fingerprint of the music with noise bursts through it, stored as if it were good, which then
 * quietly lost duplicate links and recognitions. It also skipped the stream cache, so a song the
 * phone had just played was downloaded again, in full, to be measured.
 *
 * The cache is read here and never written: a library sweep that cached every track it measured
 * would evict the music somebody actually replays. The key is the player's own
 * ([streamCacheKey]), so a track already heard is read from disk with no network at all.
 */
@Singleton
@OptIn(UnstableApi::class)
class PlaybackChainSource @Inject constructor(
    private val cacheManager: AudioCacheManager
) {

    /** A source `MediaExtractor` can read [stream] of [trackId] from. Close it when done. */
    fun open(trackId: String, stream: StreamInfo): MediaDataSource {
        val spec = DataSpec.Builder()
            .setUri(stream.uri.toUri())
            .setKey(streamCacheKey(trackId, stream.format, stream.bitRateKbps, stream.client))
            .setHttpRequestHeaders(stream.headers)
            .build()
        return Media3MediaDataSource(cacheManager.getAnalysisDataSourceFactory().createDataSource(), spec)
    }
}
