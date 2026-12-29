package com.wander.android.data.sources.agro

import com.wander.android.data.sources.agro.KolbxyzServer.Companion.ADDRESS
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What an Agro says about signing in with kolbxyz, whatever its version. */
class KolbxyzApiTest {
    private val server = KolbxyzServer()

    private suspend fun config() = server.api.config(ADDRESS).getOrThrow()

    @Test
    fun `a server that signs in with kolbxyz says where the account is`() = runTest {
        assertTrue(config().enabled)
        assertEquals("https://account.kolbxyz.xyz", config().accountUrl)
    }

    @Test
    fun `a server that keeps its own accounts does not offer it`() = runTest {
        server.config = HttpStatusCode.OK to """{"enabled":false}"""
        assertFalse(config().enabled)
    }

    /** An Agro from before answers an address it does not know with its dashboard, or with a 404. */
    @Test
    fun `a server from before does not offer it either`() = runTest {
        server.config = HttpStatusCode.OK to "<!doctype html><title>Agro</title>"
        assertFalse(config().enabled)
        server.config = HttpStatusCode.NotFound to ""
        assertFalse(config().enabled)
    }

    @Test
    fun `a server in trouble is not taken for one without it`() = runTest {
        server.config = HttpStatusCode.BadGateway to ""
        assertTrue(server.api.config(ADDRESS).isFailure)
    }

    /** It is opened on a tap, so it must be a page and not something that acts on the phone. */
    @Test
    fun `an account that is not a web address is not opened`() = runTest {
        server.config = HttpStatusCode.OK to """{"enabled":true,"account":"intent://x#Intent;end"}"""
        assertNull(config().accountUrl)
    }

    @Test
    fun `the name is the one of the kolbxyz account`() = runTest {
        server.storage.setAgroCredentials(ADDRESS, "kolb-2", "name-token", "phone")
        assertEquals("Kolb", server.api.name().getOrThrow())
        server.linkedTo = null
        assertNull(server.api.name().getOrThrow())
        server.knowsKolbxyz = false
        assertNull(server.api.name().getOrThrow())
    }

    @Test
    fun `a server from before there was a language keeps none`() = runTest {
        server.storage.setAgroCredentials(ADDRESS, "kolb-2", "language-token", "phone")
        server.language = "fr"
        assertEquals(KolbxyzLanguage(isKept = true, language = "fr"), server.api.language().getOrThrow())
        server.knowsLanguage = false
        assertEquals(KolbxyzLanguage(isKept = false, language = null), server.api.language().getOrThrow())
        server.knowsKolbxyz = false
        assertEquals(KolbxyzLanguage(isKept = false, language = null), server.api.language().getOrThrow())
    }
}
