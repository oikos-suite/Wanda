package com.wander.android.data.sources.agro

import com.wander.android.data.replay.ReplayArtistCard
import com.wander.android.data.replay.ReplayFirstPlay
import com.wander.android.data.replay.ReplayHighlights
import com.wander.android.data.replay.ReplayTrackStory
import java.time.OffsetDateTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/**
 * The selection `agroWrapped` gains on a server advertising [CAPABILITY].
 *
 * Asked for only there: an older Agro rejects a query naming a field it does not have, and the
 * whole recap would fail with it.
 */
internal const val REPLAY_HIGHLIGHTS_FIELDS = """
                firstTrack { title artist album playedAt }
                artistHighlights { name plays minutes firstPlay topTrack peakMonth }
                trackHighlights { title artist plays minutes discovered longestStreakDays }
                totalTracks totalAlbums topArtistByMonth topArtistDayShare
"""

/** How many entries the top lists carry when the server lets Wanda choose: the receipt's twenty. */
internal const val REPLAY_TOP_N = 20

/**
 * Reads the highlights out of an `agroWrapped` answer.
 *
 * An entry whose time does not parse is left out rather than given a made-up date; the card it
 * belonged to is dropped by the deck, which is the rule every other Replay figure follows.
 */
internal fun JsonObject.replayHighlights(): ReplayHighlights = ReplayHighlights(
    firstPlay = obj("firstTrack")?.let { play ->
        val at = play.instant("playedAt") ?: return@let null
        ReplayFirstPlay(
            title = play.str("title") ?: return@let null,
            artist = play.str("artist") ?: return@let null,
            album = play.str("album"),
            playedAtMillis = at
        )
    },
    artists = objects("artistHighlights").mapNotNull { card ->
        ReplayArtistCard(
            name = card.str("name") ?: return@mapNotNull null,
            plays = card.long("plays"),
            minutes = card.long("minutes"),
            firstPlayMillis = card.instant("firstPlay") ?: return@mapNotNull null,
            topTrack = card.str("topTrack") ?: return@mapNotNull null,
            peakMonth = card.long("peakMonth").toInt()
        )
    },
    tracks = objects("trackHighlights").mapNotNull { story ->
        ReplayTrackStory(
            title = story.str("title") ?: return@mapNotNull null,
            artist = story.str("artist") ?: return@mapNotNull null,
            plays = story.long("plays"),
            minutes = story.long("minutes"),
            discoveredMillis = story.instant("discovered") ?: return@mapNotNull null,
            longestStreakDays = story.long("longestStreakDays").toInt()
        )
    },
    totalTracks = long("totalTracks").toInt(),
    totalAlbums = long("totalAlbums").toInt(),
    topArtistByMonth = this["topArtistByMonth"]?.jsonArray.orEmpty()
        .map { it.jsonPrimitive.contentOrNull?.takeIf(String::isNotBlank) },
    topArtistDayShare = this["topArtistDayShare"]?.jsonPrimitive?.intOrNull
)

private fun JsonObject.instant(key: String): Long? = str(key)?.let { text ->
    try {
        OffsetDateTime.parse(text).toInstant().toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
}
