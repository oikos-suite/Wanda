package com.wander.android.data.sources.agro

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject
import javax.inject.Singleton

/** An artist this account follows. */
internal data class AgroArtistSubscription(
    val artistId: String,
    val displayName: String,
    /** What the name normalises to server-side; two spellings of one artist share it. */
    val normName: String,
    /** A namespaced id at the source it came from, such as `ytm:UC…`, when one is known. */
    val externalId: String? = null
)

/**
 * Following artists.
 *
 * Subscribing is by name rather than by id, because a name is what the app has: an artist page
 * opened from a track knows what the tag said and nothing more. The server creates the row if it
 * has never seen the name, which matters most for an artist nobody has published yet — exactly the
 * one worth being told about first.
 *
 * What they put out is not asked here. Agro's `newReleases` lists the recordings its catalogue gained
 * and when each was published to it, which says when somebody's phone analysed a song and not when the
 * song came out. `ArtistReleaseRepository` reads release dates instead.
 */
@Singleton
internal class AgroArtistsApi @Inject constructor(
    private val graphQl: AgroGraphQl
) {
    suspend fun subscribed(): Result<List<AgroArtistSubscription>> = graphQl.execute(
        """
        query Subscribed(${'$'}userId: String!) {
            subscribedArtists(userId: ${'$'}userId) { $ARTIST_FIELDS }
        }
        """.trimIndent(),
        buildJsonObject { put("userId", graphQl.userId) }
    ).map { data ->
        (data["subscribedArtists"] as? JsonArray).orEmpty().map { it.jsonObject.toSubscription() }
    }

    suspend fun isSubscribed(artist: String): Result<Boolean> = graphQl.execute(
        """
        query IsSubscribed(${'$'}userId: String!, ${'$'}artist: String!) {
            isSubscribedToArtist(userId: ${'$'}userId, artist: ${'$'}artist)
        }
        """.trimIndent(),
        buildJsonObject {
            put("userId", graphQl.userId)
            put("artist", artist)
        }
    ).map { data -> data.bool("isSubscribedToArtist") }

    suspend fun subscribe(
        artist: String,
        externalId: String? = null
    ): Result<AgroArtistSubscription?> = graphQl.execute(
        """
        mutation Subscribe(${'$'}userId: String!, ${'$'}artist: String!, ${'$'}externalId: String) {
            subscribeArtist(userId: ${'$'}userId, artist: ${'$'}artist, externalId: ${'$'}externalId) {
                $ARTIST_FIELDS
            }
        }
        """.trimIndent(),
        buildJsonObject {
            put("userId", graphQl.userId)
            put("artist", artist)
            put("externalId", externalId)
        }
    ).map { data ->
        data["subscribeArtist"]?.jsonObject?.toSubscription()
    }

    suspend fun unsubscribe(artistId: String): Result<Boolean> = graphQl.execute(
        """
        mutation Unsubscribe(${'$'}userId: String!, ${'$'}artistId: String!) {
            unsubscribeArtist(userId: ${'$'}userId, artistId: ${'$'}artistId)
        }
        """.trimIndent(),
        buildJsonObject {
            put("userId", graphQl.userId)
            put("artistId", artistId)
        }
    ).map { data -> data.bool("unsubscribeArtist") }
}

private const val ARTIST_FIELDS = "artistId displayName normName externalId"

private fun JsonObject.toSubscription() = AgroArtistSubscription(
    artistId = str("artistId").orEmpty(),
    displayName = str("displayName").orEmpty(),
    normName = str("normName").orEmpty(),
    externalId = str("externalId")
)
