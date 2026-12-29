package com.wander.android.data.sources.agro

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.sources.agro.KolbxyzServer.Companion.ADDRESS
import com.wander.android.data.sources.agro.KolbxyzServer.Companion.signedIn
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Signing in goes out through a browser and comes back by an address any app can open. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class KolbxyzSignInTest {
    private val server = KolbxyzServer()
    private val signIn = server.signIn
    private val storage = server.storage

    @Before
    fun nameTheDevice() {
        storage.setAgroDevicePetname("Pixel 9")
    }

    /** Opens the browser, and gives the state its answer has to come back with. */
    private fun begin(): String = Url(signIn.begin(ADDRESS, "Pixel 9")!!).parameters["state"]!!

    /** What `wanda://agro` does with its three parameters. */
    private suspend fun answer(code: String?, state: String, error: String?): Result<SignedIn>? =
        signIn.take(state)?.let { signIn.finish(it, code, error) }

    @Test
    fun `the browser is given the hash of a secret, never the secret`() {
        val opened = signIn.begin(ADDRESS, "Pixel 9")!!
        val address = Url(opened)
        val verifier = storage.pendingSignIn.value!!.verifier

        assertEquals("/api/v1/kolbxyz/wanda", address.encodedPath)
        assertEquals("Pixel 9", address.parameters["device"])
        assertEquals(Locale.getDefault().language, address.parameters["lang"])
        assertFalse(verifier in opened)
        val hash = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray())
        assertEquals(Base64.getUrlEncoder().withoutPadding().encodeToString(hash), address.parameters["challenge"])
    }

    @Test
    fun `every sign-in has a secret of its own`() {
        val first = begin()
        val secret = storage.pendingSignIn.value!!.verifier
        assertNotEquals(first, begin())
        assertNotEquals(secret, storage.pendingSignIn.value!!.verifier)
    }

    @Test
    fun `coming back pairs this device`() = runTest {
        val state = begin()
        val secret = storage.pendingSignIn.value!!.verifier

        val arrived = answer("the-code", state, error = null)!!.getOrThrow()

        val traded = server.askedOf("wanda/token").single()
        assertEquals("the-code", traded.str("code"))
        assertEquals(secret, traded.str("verifier"))
        assertEquals("kolb", storage.agroUsername)
        assertEquals("Kolb", arrived.name)
        assertEquals("Pixel 9", arrived.petname)
        assertNull(storage.pendingSignIn.value)
    }

    /** Any page can open the address Wanda comes back by. It has to know what this phone asked. */
    @Test
    fun `an answer to nothing this phone asked does nothing`() = runTest {
        assertNull(answer("code", "state", error = null))

        val state = begin()
        assertNull(answer("code", "another", error = null))
        assertNull(answer(null, "another", error = "cancelled"))
        assertTrue(server.asked.isEmpty())

        assertTrue(answer("code", state, error = null)!!.isSuccess)
    }

    @Test
    fun `an answer works once`() = runTest {
        val state = begin()
        answer("code", state, error = null)
        assertNull(answer("code", state, error = null))
    }

    @Test
    fun `saying no in the browser signs nobody in`() = runTest {
        val refused = answer(null, begin(), error = "cancelled")!!.exceptionOrNull()
        assertTrue(refused is AgroAuthError.Cancelled)
        assertTrue(server.asked.isEmpty())
        assertFalse(storage.agroConfigured.value)
    }

    @Test
    fun `a code that ran out is said to have`() = runTest {
        server.token = HttpStatusCode.BadRequest to """{"error":"start_again"}"""
        val refused = answer("code", begin(), error = null)!!.exceptionOrNull()
        assertTrue(refused is AgroAuthError.StartAgain)
        assertFalse(storage.agroConfigured.value)
    }

    @Test
    fun `a sign-in that fails leaves the pairing there was`() = runTest {
        storage.setAgroCredentials(ADDRESS, "before", "before-token", "phone")
        server.registers = false
        assertTrue(answer("code", begin(), error = null)!!.isFailure)
        assertEquals("before", storage.agroUsername)
        assertEquals("before-token", storage.agroApiKey)
    }

    /** Coming back to the same things, as after the server moved to kolbxyz, asks for no passphrase. */
    @Test
    fun `the vault stays open for whoever it belongs to`() = runTest {
        storage.setAgroCredentials(ADDRESS, "Kolb", "before-token", "phone")
        storage.agroVaultKey = ByteArray(32) { 7 }
        answer("code", begin(), error = null)!!.getOrThrow()
        assertArrayEquals(ByteArray(32) { 7 }, storage.agroVaultKey)
    }

    /** What this phone sent next would be sealed with a key its new owner does not have. */
    @Test
    fun `the vault key of somebody else is let go`() = runTest {
        storage.setAgroCredentials(ADDRESS, "before", "before-token", "phone")
        storage.agroVaultKey = ByteArray(32) { 7 }
        server.token = HttpStatusCode.OK to signedIn("kolb-2")
        answer("code", begin(), error = null)!!.getOrThrow()
        assertEquals("kolb-2", storage.agroUsername)
        assertNull(storage.agroVaultKey)
    }

    @Test
    fun `cancelling here forgets the secret`() {
        begin()
        signIn.forget()
        assertNull(storage.pendingSignIn.value)
    }

    @Test
    fun `an address that is not one opens nothing`() {
        assertNull(signIn.begin("ftp://agro.test", "Pixel 9"))
        assertNull(storage.pendingSignIn.value)
    }
}
