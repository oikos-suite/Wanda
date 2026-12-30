package com.wander.android.data.repository

import com.wander.android.core.database.dao.TrackLyricsDao
import com.wander.android.core.database.entity.TrackLyricsEntity
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsState
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.data.sources.IMusicSource
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.parameter
import android.util.Log
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class LrclibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val albumName: String? = null,
    val duration: Double? = null,
    val instrumental: Boolean = false,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

@Singleton
class LyricsRepository @Inject constructor(
    private val sources: Set<@JvmSuppressWildcards IMusicSource>,
    private val trackLyricsDao: TrackLyricsDao,
    private val client: HttpClient,
    private val secureStorage: SecureStorage
) {
    private val lrclibBaseUrl = "https://lrclib.net/api/get"

    companion object {
        private const val TAG = "LyricsRepository"

        /**
         * How long a "there are none" answer is trusted before asking again.
         *
         * Long, because the answer rarely changes: LRCLIB gaining lyrics for a track that had none
         * is a real event but a slow one, and the cost of being a month late is a month of correct
         * offline behaviour.
         */
        private const val ABSENCE_TTL_MS = 30L * 24 * 60 * 60 * 1000

        /** `source` values that mark a textless row rather than name where lyrics came from. */
        private const val ABSENT_SOURCE = "None"
        private const val INSTRUMENTAL_SOURCE = "Instrumental"
    }

    suspend fun getLyrics(
        trackId: String,
        trackTitle: String,
        artistName: String,
        albumName: String? = null,
        durationSeconds: Long? = null
    ): LyricsState = withContext(Dispatchers.IO) {
        // Step 1: Check offline Room database (source-agnostic: by trackId or by title & artist)
        val cached = trackLyricsDao.findLyricsForTrackOrMetadata(
            trackId,
            trackTitle.trim(),
            artistName.trim(),
            durationSeconds?.times(1000)
        )
            ?: trackLyricsDao.getLyricsForTrack(trackId)
        if (cached != null) {
            if (cached.trackId != trackId && cached.plainLyrics.isNotBlank()) {
                // Link these lyrics to the current trackId so future lookups are instant,
                // then drop the old row so it doesn't linger as a duplicate search hit.
                //
                // Textless rows are left where they are: they carry a negative answer, not lyrics,
                // and relinking one would put a contentless entry into the search index.
                val staleTrackId = cached.trackId
                // What another source answered about word timing says nothing of this one's.
                val isSameSource = sourceOf(staleTrackId) == sourceOf(trackId)
                trackLyricsDao.saveLyricsWithFts(
                    cached.copy(trackId = trackId, wordsAsked = cached.wordsAsked && isSameSource)
                )
                trackLyricsDao.deleteLyricsWithFts(staleTrackId)
            }
            cached.toLyrics(trackId)?.let { return@withContext LyricsState.Present(it) }
            // A row with no text is a remembered negative answer. Re-ask only once it has aged
            // out: a track can acquire lyrics upstream, but not often enough to pay for a request
            // on every panel open.
            val absentSince = cached.absentSince
            if (absentSince != null && System.currentTimeMillis() - absentSince < ABSENCE_TTL_MS) {
                return@withContext if (cached.source == INSTRUMENTAL_SOURCE) {
                    LyricsState.Instrumental
                } else {
                    LyricsState.Absent
                }
            }
        }

        // Step 2: Check source-native lyrics — for a local file its own tags and a `.lrc` beside
        // it; for a server, what the server holds (Navidrome's structured lyrics, Deezer's).
        val matchingSource = sourceOf(trackId)
        val nativeResult = matchingSource?.getLyrics(trackId)
        // The source could not be asked (offline, server down). Nothing below may then claim the
        // track has no lyrics, and no absence is remembered: the next open has to ask it again.
        val nativeUnreachable = nativeResult?.exceptionOrNull() is IOException
        val nativeLyrics = nativeResult?.getOrNull()
        val wordsAsked = nativeResult?.isSuccess == true && matchingSource.timesWords()
        if (nativeLyrics != null && nativeLyrics.lines.isNotEmpty()) {
            trackLyricsDao.saveLyricsWithFts(nativeLyrics.toCacheRow(wordsAsked))
            return@withContext LyricsState.Present(nativeLyrics)
        }

        // Step 3: Fallback to privacy-friendly LRCLIB — never called without explicit consent,
        // since this sends local track metadata to a third party.
        if (!secureStorage.isExternalLyricsEnabled.value) {
            return@withContext if (nativeUnreachable) LyricsState.Unreachable else LyricsState.Absent
        }
        try {
            val response: LrclibResponse = client.get(lrclibBaseUrl) {
                parameter("track_name", trackTitle)
                parameter("artist_name", artistName)
                if (!albumName.isNullOrBlank()) parameter("album_name", albumName)
                if (durationSeconds != null && durationSeconds > 0) parameter("duration", durationSeconds)
            }.body()

            if (!response.syncedLyrics.isNullOrBlank()) {
                val lines = parseLrc(response.syncedLyrics)
                val plain = response.plainLyrics ?: lines.joinToString("\n") { it.text }
                trackLyricsDao.saveLyricsWithFts(
                    TrackLyricsEntity(
                        trackId = trackId,
                        plainLyrics = plain,
                        syncedLyrics = response.syncedLyrics,
                        source = "LRCLIB",
                        wordsAsked = wordsAsked
                    )
                )
                return@withContext LyricsState.Present(
                    LyricsData(
                        trackId = trackId,
                        isSynced = true,
                        plainLyrics = plain,
                        lines = lines,
                        source = "LRCLIB"
                    )
                )
            } else if (!response.plainLyrics.isNullOrBlank()) {
                trackLyricsDao.saveLyricsWithFts(
                    TrackLyricsEntity(
                        trackId = trackId,
                        plainLyrics = response.plainLyrics,
                        syncedLyrics = null,
                        source = "LRCLIB (Plain)",
                        wordsAsked = wordsAsked
                    )
                )
                return@withContext LyricsState.Present(
                    LyricsData(
                        trackId = trackId,
                        isSynced = false,
                        plainLyrics = response.plainLyrics,
                        source = "LRCLIB (Plain)"
                    )
                )
            }
            // Answered, with nothing in it. LRCLIB knows this recording and is telling us it has
            // no words, or none it holds — either way that is an answer worth remembering.
            return@withContext if (nativeUnreachable && !response.instrumental) {
                LyricsState.Unreachable
            } else if (response.instrumental) {
                rememberAbsence(trackId, INSTRUMENTAL_SOURCE)
                LyricsState.Instrumental
            } else {
                rememberAbsence(trackId, ABSENT_SOURCE)
                LyricsState.Absent
            }
        } catch (e: ClientRequestException) {
            // 404 is LRCLIB saying it has no match, which is a fact about the track and keeps —
            // unless the track's own server, which may still hold some, could not be asked.
            if (nativeUnreachable) return@withContext LyricsState.Unreachable
            rememberAbsence(trackId, ABSENT_SOURCE)
            return@withContext LyricsState.Absent
        } catch (e: IOException) {
            // Offline or DNS failure: the question never got asked. Record nothing, so the next
            // attempt still tries, and say so rather than claiming the track has no lyrics.
            Log.i(TAG, "Could not reach LRCLIB: ${e.javaClass.simpleName}")
            return@withContext LyricsState.Unreachable
        }
    }

    /**
     * The lyrics of [trackId] again with the time of each word, when its own source has it and the
     * kept copy dates from before it was asked, or came from elsewhere. Null when there is nothing
     * better than that copy, which stays as it is until the better one is here.
     *
     * One request a track, ever, made when the song plays: a source that answers is not asked
     * again. One that cannot be reached, or does not time words yet, leaves the question open.
     */
    suspend fun findWordTiming(trackId: String): LyricsState.Present? = withContext(Dispatchers.IO) {
        val kept = trackLyricsDao.getLyricsForTrack(trackId)
            ?.takeIf { it.absentSince == null && it.timedLines == null && !it.wordsAsked }
            ?: return@withContext null
        val source = sourceOf(trackId)?.takeIf { it.timesWords() } ?: return@withContext null
        val answer = source.getLyrics(trackId)
        if (answer.isFailure) return@withContext null
        val lyrics = answer.getOrNull()?.takeIf { it.syncType == LyricsSyncType.WORD_SYNCED }
        if (lyrics == null) {
            trackLyricsDao.insertLyrics(kept.copy(wordsAsked = true))
            return@withContext null
        }
        trackLyricsDao.saveLyricsWithFts(lyrics.toCacheRow(wordsAsked = true))
        LyricsState.Present(lyrics)
    }

    private fun sourceOf(trackId: String): IMusicSource? =
        sources.firstOrNull { it.capabilities.lyrics && trackId.startsWith(it.sourceType.idPrefix) }

    /**
     * Writes the textless row that says "asked, and there are none".
     *
     * It deliberately does not go through `saveLyricsWithFts`: there is nothing to index, and an
     * empty FTS entry would put a contentless hit in front of lyric search.
     */
    private suspend fun rememberAbsence(trackId: String, source: String) {
        trackLyricsDao.insertLyrics(
            TrackLyricsEntity(
                trackId = trackId,
                plainLyrics = "",
                syncedLyrics = null,
                source = source,
                absentSince = System.currentTimeMillis()
            )
        )
        trackLyricsDao.deleteFts(trackId)
    }

    fun parseLrc(lrcContent: String): List<LyricLine> = LrcParser.parse(lrcContent)
}
