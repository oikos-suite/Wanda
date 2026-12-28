package com.wander.android.data.sources.deezer

import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import okhttp3.HttpUrl.Companion.toHttpUrl

/** An artist Deezer lists under a name. Several can share one, so [fans] helps tell them apart. */
internal data class DeezerArtistMatch(val id: String, val name: String, val fans: Long)

/** A record as an artist's discography lists it. [type] is Deezer's own word: album, ep, single, compile. */
internal data class DeezerRecord(
    val id: String,
    val title: String,
    val type: String,
    val releasedOn: LocalDate,
    val coverUrl: String?
)

/**
 * What Deezer's public catalogue says came out, and when.
 *
 * No account and no key: the artist's name is all that is sent, and only while the user has new
 * release checks turned on, a setting that names Deezer.
 */
@Singleton
internal class DeezerReleasesApi @Inject constructor(
    private val api: DeezerApiClient
) {
    suspend fun artistsNamed(name: String): Result<List<DeezerArtistMatch>> {
        val url = "$BASE/search/artist".toHttpUrl().newBuilder()
            .addQueryParameter("q", name)
            .addQueryParameter("limit", "15")
            .build()
        return get(url.toString()).map(::parseArtists)
    }

    /** Every record by [artistId]. Whole, because Deezer does not list them by date. */
    suspend fun discography(artistId: String): Result<List<DeezerRecord>> =
        get("$BASE/artist/$artistId/albums?limit=1000").map(::parseRecords)

    /** The ISRC of each track on [recordId]: the code a recording is given once, when it is first issued. */
    suspend fun recordingCodes(recordId: String): Result<List<String>> =
        get("$BASE/album/$recordId/tracks?limit=200").map(::parseCodes)

    private suspend fun get(url: String): Result<JsonElement> = withContext(Dispatchers.IO) { api.fetchJson(url) }

    internal companion object {
        private const val BASE = "https://api.deezer.com"

        fun parseArtists(root: JsonElement): List<DeezerArtistMatch> = root.rows().mapNotNull { row ->
            val id = row.text("id") ?: return@mapNotNull null
            val name = row.text("name") ?: return@mapNotNull null
            DeezerArtistMatch(id, name, row.text("nb_fan")?.toLongOrNull() ?: 0L)
        }

        /** Records without a readable date are left out: Deezer writes `0000-00-00` when it has none. */
        fun parseRecords(root: JsonElement): List<DeezerRecord> = root.rows().mapNotNull { row ->
            val id = row.text("id") ?: return@mapNotNull null
            val title = row.text("title") ?: return@mapNotNull null
            val date = row.text("release_date")?.let(::dateOf) ?: return@mapNotNull null
            DeezerRecord(id, title, row.text("record_type").orEmpty(), date, row.text("cover_big"))
        }

        fun parseCodes(root: JsonElement): List<String> = root.rows().mapNotNull { it.text("isrc") }

        private fun dateOf(raw: String): LocalDate? = try {
            LocalDate.parse(raw)
        } catch (_: DateTimeParseException) {
            null
        }

        private fun JsonElement.rows(): List<JsonObject> = jsonObject["data"]?.jsonArray.orEmpty().map { it.jsonObject }

        private fun JsonObject.text(key: String): String? =
            (this[key] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.content?.takeIf { it.isNotBlank() }
    }
}
