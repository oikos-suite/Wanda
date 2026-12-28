package com.wander.android.data.sources.agro

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.sources.agro.KolbxyzServer.Companion.ADDRESS
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** Pairing with a passphrase makes the account's vault key, but only one device can be the first. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class AgroPairingVaultTest {
    private val server = KolbxyzServer()

    @Before
    fun nameTheDevice() = server.storage.setAgroDevicePetname("Pixel 9")

    private suspend fun pair() = server.pairing.pairWithPassphrase(ADDRESS, "kolb", "maple river").getOrThrow()

    @Test
    fun `the first device keeps the key it made`() = runTest {
        pair()
        assertNotNull(server.storage.agroVaultKey)
    }

    /** Kept, it would seal backups that no other device could ever open. */
    @Test
    fun `a key the server did not take is not kept`() = runTest {
        server.enrolled = false
        pair()
        assertNull(server.storage.agroVaultKey)
    }
}
