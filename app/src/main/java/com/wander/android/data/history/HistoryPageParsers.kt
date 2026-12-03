package com.wander.android.data.history

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Reading one page of history from each service's API into [ImportedPage].
 *
 * Pure, so `HistoryPageParsersTest` can feed recorded answers without a network.
 */
internal object HistoryPageParsers {

    /**
     * Last.fm's `user.getRecentTracks`. Pages are numbered from 1, newest first; a track playing
     * right now comes first, flagged `nowplaying` and without a date, and is not a listen yet.
     */
    fun lastFm(json: JsonObject, page: Int): ImportedPage {
        val recent = json["recenttracks"] as? JsonObject ?: return ImportedPage(emptyList(), 0, null)
        // A page of one comes back as a bare object instead of an array of one.
        val tracks = when (val raw = recent["track"]) {
            is JsonArray -> raw.mapNotNull { it as? JsonObject }
            is JsonObject -> listOf(raw)
            else -> emptyList()
        }
        var skipped = 0
        val listens = tracks.mapNotNull { track ->
            val seconds = (track["date"] as? JsonObject)?.text("uts")?.toLongOrNull()
            val artist = (track["artist"] as? JsonObject)?.text("#text")?.trim().orEmpty()
            val title = track.text("name")?.trim().orEmpty()
            if (seconds == null || !isListen(seconds, artist, title)) {
                // The now-playing entry is not a listen, so it is not counted as a skipped one.
                if (seconds != null || !track.isNowPlaying()) skipped++
                return@mapNotNull null
            }
            ImportedListen(
                title = title,
                artist = artist,
                album = (track["album"] as? JsonObject)?.text("#text")?.trim()?.ifEmpty { null },
                durationMs = 0L,
                startedAtSeconds = seconds,
                uid = lastFmUid(seconds, artist, title)
            )
        }
        val totalPages = (recent["@attr"] as? JsonObject)?.text("totalPages")?.toIntOrNull() ?: page
        return ImportedPage(listens, skipped, next = if (page < totalPages) (page + 1).toLong() else null)
    }

    /**
     * ListenBrainz's `GET /1/user/{name}/listens`, newest first. The next page is asked for with
     * `max_ts`, which is exclusive: one second past the oldest listen here, so a second shared by
     * listens on both sides of the page edge is read again rather than lost. The listens read twice
     * are dropped by their [ImportedListen.uid].
     */
    fun listenBrainz(json: JsonObject, requested: Int): ImportedPage {
        val listens = ((json["payload"] as? JsonObject)?.get("listens") as? JsonArray).orEmpty()
        var skipped = 0
        val parsed = listens.mapNotNull { element ->
            val listen = element as? JsonObject
            val meta = listen?.get("track_metadata") as? JsonObject
            val seconds = listen?.get("listened_at")?.jsonPrimitive?.longOrNull
            val artist = meta?.text("artist_name")?.trim().orEmpty()
            val title = meta?.text("track_name")?.trim().orEmpty()
            if (seconds == null || !isListen(seconds, artist, title)) {
                skipped++
                return@mapNotNull null
            }
            ImportedListen(
                title = title,
                artist = artist,
                album = meta?.text("release_name")?.trim()?.ifEmpty { null },
                durationMs = (meta?.get("additional_info") as? JsonObject)?.durationMs() ?: 0L,
                startedAtSeconds = seconds,
                uid = listenBrainzUid(listen?.get("recording_msid")?.textOrNull(), seconds, artist, title)
            )
        }
        val oldest = parsed.minOfOrNull { it.startedAtSeconds }
        // A short page is the end of the history; a full one may have more behind it.
        val next = if (listens.size < requested || oldest == null) null else oldest + 1
        return ImportedPage(parsed, skipped, next)
    }

    private fun isListen(seconds: Long, artist: String, title: String): Boolean =
        seconds > 0 && artist.isNotEmpty() && title.isNotEmpty()

    private fun JsonObject.text(key: String): String? = get(key)?.textOrNull()

    private fun JsonElement.textOrNull(): String? = (this as? kotlinx.serialization.json.JsonPrimitive)?.contentOrNull

    private fun JsonObject.isNowPlaying(): Boolean =
        (get("@attr") as? JsonObject)?.text("nowplaying") == "true"

    private fun JsonObject.durationMs(): Long? =
        get("duration_ms")?.jsonPrimitive?.longOrNull
            ?: get("duration")?.jsonPrimitive?.longOrNull?.times(MS_PER_SECOND)

    private const val MS_PER_SECOND = 1000L
}
