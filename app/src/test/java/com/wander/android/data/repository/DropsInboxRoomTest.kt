package com.wander.android.data.repository

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.database.WanderDatabase
import com.wander.android.core.database.foldDatabase
import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.IdentityKeyManager
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.agro.AgroDropsApi
import com.wander.android.data.sources.agro.AgroGraphQl
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What a check made while Wanda is closed finds to announce in the inbox. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class DropsInboxRoomTest {
    private lateinit var db: WanderDatabase
    private lateinit var drops: DropsRepository

    /** What the server lists, or null for one out of reach. */
    private var inbox: List<String>? = emptyList()

    @Before
    fun open() {
        db = foldDatabase()
        val storage = SecureStorage(FakeSharedPreferences())
        storage.setAgroCredentials("https://agro.test", "me", "key-${System.nanoTime()}", "phone")
        val client = HttpClient(
            MockEngine {
                inbox?.let { respond("""{"data":{"inbox":[${it.joinToString()}]}}""") }
                    ?: respond("", HttpStatusCode.ServiceUnavailable)
            }
        )
        val api = AgroDropsApi(AgroGraphQl(client, storage), IdentityKeyManager(storage), storage)
        drops = DropsRepository(api, db.dropDao())
    }

    @After
    fun close() = db.close()

    @Test
    fun aSongIsNewsOnceOldestFirst() = runTest {
        inbox = listOf(drop("b", "ana", at = "2026-12-28T10:00:00Z"), drop("a", "ana", at = "2026-12-28T09:00:00Z"))
        assertEquals(listOf("a", "b"), arrived())
        assertEquals(emptyList<String>(), arrived())
    }

    @Test
    fun aSongAlreadyHeardElsewhereIsNotNewsAndItsSenderIsNoLongerWaiting() = runTest {
        inbox = listOf(drop("a", "ana"), drop("b", "bo"))
        assertEquals(setOf("ana", "bo"), drops.refreshInbox().getOrThrow().unreadFrom)

        inbox = listOf(drop("a", "ana", read = true), drop("b", "bo"), drop("c", "cy", read = true))
        val read = drops.refreshInbox().getOrThrow()
        assertEquals(emptyList<String>(), read.arrived.map { it.id })
        assertEquals(setOf("bo"), read.unreadFrom)
    }

    @Test
    fun aServerOutOfReachLosesNothing() = runTest {
        inbox = null
        assertTrue(drops.refreshInbox().isFailure)
        inbox = listOf(drop("a", "ana"))
        assertEquals(listOf("a"), arrived())
    }

    private suspend fun arrived() = drops.refreshInbox().getOrThrow().arrived.map { it.id }

    private fun drop(id: String, from: String, at: String = "2026-12-28T09:00:00Z", read: Boolean = false) =
        """{"id":"$id","fromUser":"$from","toUser":"me","trackTitle":"One More Time","artistName":"Daft Punk",
            "isEncrypted":false,"createdAt":"$at","readAt":${if (read) "\"$at\"" else "null"},"archived":false}"""
}
