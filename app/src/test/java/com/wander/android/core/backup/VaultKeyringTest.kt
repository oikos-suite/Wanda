package com.wander.android.core.backup

import com.wander.android.core.network.UserFacingException
import com.wander.android.core.security.AgroVault
import com.wander.android.data.sources.agro.AgroVaultApi
import com.wander.android.data.sources.agro.KolbxyzServer
import com.wander.android.data.sources.agro.str
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The vault key reaches a phone sealed; only its owner's passphrase or code opens it. */
class VaultKeyringTest {
    private val server = KolbxyzServer()
    private val storage = server.storage
    private val keyring =
        VaultKeyring(AgroVaultApi(server.graphQl, storage, OkHttpClient()), server.graphQl, server.api, storage)

    @Before
    fun pair() = storage.setAgroCredentials(KolbxyzServer.ADDRESS, "kolb", "token-${System.nanoTime()}", "phone")

    /** What the server hands back for a key sealed under [secret]. */
    private fun seal(key: ByteArray, secret: String) {
        val salt = AgroVault.newSalt()
        val wrapped = AgroVault.wrapKey(key, AgroVault.deriveWrappingKey(secret, salt))
        val hex = salt.joinToString("") { "%02x".format(it) }
        server.envelope = """{"vaultSalt":"$hex","vaultKeyWrapped":"$wrapped"}"""
    }

    @Test
    fun `a key made before is opened, not replaced`() = runTest {
        seal(AgroVault.newVaultKey(), "maple river stone cloud")
        assertEquals(VaultLock.SEALED, keyring.lock())
    }

    @Test
    fun `somebody without a passphrase gets a code`() = runTest {
        assertEquals(VaultLock.NO_KEY, keyring.lock())
    }

    /** There the passphrase is what every other device tries, so a code would lock them out. */
    @Test
    fun `an account with its own passphrase does not`() = runTest {
        server.linkedTo = null
        assertTrue(runCatching { keyring.lock() }.exceptionOrNull() is UserFacingException)
    }

    @Test
    fun `the passphrase from before opens it`() = runTest {
        val key = AgroVault.newVaultKey()
        seal(key, "maple river stone cloud")
        keyring.unlock(" maple river stone cloud ")
        assertArrayEquals(key, storage.agroVaultKey)
    }

    @Test
    fun `a code opens it however it is typed`() = runTest {
        val key = AgroVault.newVaultKey()
        val code = VaultCode.new()
        seal(key, code)
        keyring.unlock(code.lowercase().replace("-", " "))
        assertArrayEquals(key, storage.agroVaultKey)
    }

    @Test
    fun `a wrong secret opens nothing`() = runTest {
        seal(AgroVault.newVaultKey(), "maple river stone cloud")
        val wrong = runCatching { keyring.unlock("maple river stone") }.exceptionOrNull()
        assertTrue(wrong is AgroVault.VaultException)
        assertNull(storage.agroVaultKey)
    }

    @Test
    fun `the server is given the new key sealed, and never the code`() = runTest {
        val code = VaultCode.new()
        assertTrue(keyring.create(code))

        val sent = server.askedOf("graphql").last().getValue("variables").jsonObject
        assertFalse(server.asked.toString().contains(code))
        assertEquals("kolb", sent.str("userId"))
        val opened = AgroVault.unwrapWithPassphrase(code, sent.str("vaultSalt")!!, sent.str("vaultKeyWrapped")!!)
        assertArrayEquals(opened, storage.agroVaultKey)
    }

    /** Two phones set up at once: the first one's key is the account's, this one has to open it. */
    @Test
    fun `a key made on another phone meanwhile wins`() = runTest {
        server.enrolled = false
        assertFalse(keyring.create(VaultCode.new()))
        assertNull(storage.agroVaultKey)
    }
}
