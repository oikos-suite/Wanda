package com.wander.android.data.repository

import com.wander.android.data.sources.agro.KolbxyzServer
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Whose name it is decides whether Wanda lets it be edited, so a guess will not do. */
class KolbxyzRepositoryTest {
    private val server = KolbxyzServer()
    private val repository = KolbxyzRepository(server.api, server.storage)

    @Before
    fun pair() = server.storage.setAgroCredentials(KolbxyzServer.ADDRESS, "kolb", "token-${System.nanoTime()}", "phone")

    @Test
    fun `a kolbxyz account comes with the page its name is changed on`() = runTest {
        assertEquals(
            KolbxyzPerson("Kolb", "https://account.kolbxyz.xyz/#you"),
            repository.me().getOrThrow()
        )
    }

    @Test
    fun `an account the server keeps itself is nobody's but its own`() = runTest {
        server.linkedTo = null
        assertEquals(null, repository.me().getOrThrow())
        server.knowsKolbxyz = false
        assertEquals(null, repository.me().getOrThrow())
    }

    @Test
    fun `not being told where the account is does not make it an ordinary one`() = runTest {
        server.config = HttpStatusCode.BadGateway to ""
        assertTrue(repository.me().isFailure)
    }
}
