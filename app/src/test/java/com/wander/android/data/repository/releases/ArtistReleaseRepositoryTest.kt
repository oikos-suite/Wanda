package com.wander.android.data.repository.releases

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.ArtistSubscriptionRepository
import com.wander.android.data.sources.agro.AgroArtistsApi
import com.wander.android.data.sources.agro.AgroGraphQl
import com.wander.android.data.sources.deezer.DeezerApiClient
import com.wander.android.data.sources.deezer.DeezerReleasesApi
import com.wander.android.data.sources.ytmusic.GoogleAccountManager
import com.wander.android.data.sources.ytmusic.InnerTubeClient
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** A follow, a discography and a calendar: what is announced, and that nothing is announced twice. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class ArtistReleaseRepositoryTest {
    private lateinit var db: WanderDatabase
    private lateinit var repository: ArtistReleaseRepository

    private val dayOne = LocalDate.of(2026, 12, 1)
    private var today = dayOne

    /** What Agro answers: the artists followed, or null for a server out of reach. */
    private var follows: List<String>? = listOf("Daft Punk")

    /** What Deezer lists, by artist name: each record as (id, title, day, ISRC). */
    private val catalogue = mutableMapOf<String, List<Record>>()

    /** Artists whose discography Deezer refuses to give. */
    private val refused = mutableSetOf<String>()

    private data class Record(val id: Int, val title: String, val on: LocalDate, val isrc: String)

    @Before
    fun open() {
        db = foldDatabase()
        val storage = SecureStorage(FakeSharedPreferences())
        storage.setAgroCredentials("https://agro.test", "me", "key-${System.nanoTime()}", "phone")
        val agro = HttpClient(
            MockEngine { follows?.let { respond(followsJson(it)) } ?: respond("", HttpStatusCode.ServiceUnavailable) }
        )
        val deezer = DeezerReleasesApi(DeezerApiClient(fakeDeezer()))
        repository = ArtistReleaseRepository(
            ArtistSubscriptionRepository(
                AgroArtistsApi(AgroGraphQl(agro, storage)),
                InnerTubeClient(GoogleAccountManager(storage), agro),
                storage
            ),
            DeezerArtistFinder(deezer, db.trackDao()),
            deezer,
            db.artistReleaseDao(),
            object : Clock() {
                override fun getZone(): ZoneId = ZoneOffset.UTC
                override fun withZone(zone: ZoneId): Clock = this
                override fun instant(): Instant = today.atTime(9, 0).toInstant(ZoneOffset.UTC)
            }
        )
    }

    @After
    fun close() = db.close()

    /** The bug this replaced: a song from 2001 was news the day somebody's phone first analysed it. */
    @Test
    fun oldRecordsAreNeverNews() = runTest {
        catalogue["Daft Punk"] = listOf(Record(1, "Discovery", LocalDate.of(2001, 3, 7), "GBDUW0000053"))
        repository.check().getOrThrow()
        today = dayOne.plusDays(1)
        repository.check().getOrThrow()

        assertEquals(emptyList<String>(), listed())
        assertEquals(emptyList<String>(), news())
    }

    @Test
    fun aRecordIsNewsOnceAndOnlyOnce() = runTest {
        repository.check().getOrThrow()
        today = dayOne.plusDays(3)
        catalogue["Daft Punk"] = listOf(Record(2, "Encore", today, "GBDUW2600001"))
        repository.check().getOrThrow()

        assertEquals(listOf("Encore"), news())
        // Not marked, as when notifications are blocked: still waiting.
        assertEquals(listOf("Encore"), news())
        repository.markAnnounced(repository.unannounced())
        assertEquals(emptyList<String>(), news())

        today = dayOne.plusDays(4)
        repository.check().getOrThrow()
        assertEquals(emptyList<String>(), news())
        assertEquals(listOf("Encore"), listed())
    }

    @Test
    fun whatCameOutBeforeTheFollowIsListedButNotAnnounced() = runTest {
        catalogue["Daft Punk"] = listOf(Record(2, "Last week", dayOne.minusDays(7), "GBDUW2600001"))
        repository.check().getOrThrow()

        assertEquals(listOf("Last week"), listed())
        assertEquals(emptyList<String>(), news())
    }

    @Test
    fun oldSongsInANewSleeveAreNotNews() = runTest {
        catalogue["Daft Punk"] = listOf(Record(3, "The Singles", dayOne, "GBDUW9700012"))
        repository.check().getOrThrow()

        assertEquals(emptyList<String>(), listed())
        assertEquals(emptyList<String>(), news())
    }

    @Test
    fun aHomeServerOutOfReachDoesNotStopTheChecks() = runTest {
        repository.check().getOrThrow()
        follows = null
        today = dayOne.plusDays(1)
        catalogue["Daft Punk"] = listOf(Record(2, "Encore", today, "GBDUW2600001"))
        repository.check()

        assertEquals(listOf("Encore"), news())
    }

    @Test
    fun oneArtistFailingDoesNotSilenceTheOthers() = runTest {
        follows = listOf("Daft Punk", "Air")
        refused += "Daft Punk"
        catalogue["Air"] = listOf(Record(5, "Moonrise", dayOne, "FRZ112600001"))

        assertTrue(repository.check().isFailure)
        assertEquals(listOf("Moonrise"), news())

        refused.clear()
        catalogue["Daft Punk"] = listOf(Record(2, "Encore", dayOne, "GBDUW2600001"))
        repository.check().getOrThrow()
        assertEquals(setOf("Encore", "Moonrise"), news().toSet())
    }

    @Test
    fun unfollowingTakesTheirRecordsAway() = runTest {
        catalogue["Daft Punk"] = listOf(Record(2, "Encore", dayOne, "GBDUW2600001"))
        repository.check().getOrThrow()
        follows = emptyList()
        repository.check().getOrThrow()

        assertEquals(emptyList<String>(), listed())
        assertEquals(emptyList<String>(), news())
    }

    private suspend fun news() = repository.unannounced().map { it.title }

    private suspend fun listed() = repository.observeSince(today.minusDays(30)).first().map { it.title }

    private fun followsJson(names: List<String>) = names.joinToString(
        prefix = """{"data":{"subscribedArtists":[""",
        postfix = "]}}"
    ) { """{"artistId":"agro-$it","displayName":"$it","normName":"$it"}""" }

    /** Artist ids here are names, spaces dashed, so a request path says who it is about. */
    private fun fakeDeezer() = OkHttpClient.Builder().addInterceptor { chain ->
        val url = chain.request().url
        val rows = when {
            url.encodedPath == "/search/artist" -> url.queryParameter("q").orEmpty()
                .let { listOf("""{"id":"${it.replace(' ', '-')}","name":"$it","nb_fan":1}""") }
            url.encodedPath.startsWith("/artist/") -> url.pathSegments[1].replace('-', ' ').let { name ->
                if (name in refused) null else catalogue[name].orEmpty().map(::recordJson)
            }
            else -> catalogue.values.flatten().filter { it.id.toString() == url.pathSegments[1] }
                .map { """{"id":1,"isrc":"${it.isrc}"}""" }
        }
        val body = rows?.joinToString(prefix = """{"data":[""", postfix = "]}")
            ?: """{"error":{"type":"Exception","message":"Quota limit exceeded","code":4}}"""
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK")
            .body(body.toResponseBody()).build()
    }.build()

    private fun recordJson(record: Record) =
        """{"id":${record.id},"title":"${record.title}","record_type":"album","release_date":"${record.on}"}"""
}
