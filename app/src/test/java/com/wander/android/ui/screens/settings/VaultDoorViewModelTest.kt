package com.wander.android.ui.screens.settings

import com.wander.android.R
import com.wander.android.core.backup.VaultKeyring
import com.wander.android.core.security.AgroVault
import com.wander.android.core.text.uiText
import com.wander.android.data.sources.agro.AgroVaultApi
import com.wander.android.data.sources.agro.KolbxyzServer
import com.wander.android.data.sources.agro.str
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonObject
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** What somebody is shown while their vault is opened on this phone. */
@OptIn(ExperimentalCoroutinesApi::class)
class VaultDoorViewModelTest {
    private val server = KolbxyzServer()
    private val storage = server.storage
    private val door by lazy {
        val api = AgroVaultApi(server.graphQl, storage, OkHttpClient())
        VaultDoorViewModel(VaultKeyring(api, server.graphQl, server.api, storage))
    }

    @Before
    fun pair() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        storage.setAgroCredentials(KolbxyzServer.ADDRESS, "kolb", "token-${System.nanoTime()}", "phone")
    }

    @After
    fun letMainGo() = Dispatchers.resetMain()

    private inline fun <reified T : VaultDoor> await(noinline settled: (T) -> Boolean = { true }): T = runBlocking {
        door.door.first { it is T && settled(it) } as T
    }

    private fun seal(secret: String) {
        val salt = AgroVault.newSalt()
        val wrapped = AgroVault.wrapKey(AgroVault.newVaultKey(), AgroVault.deriveWrappingKey(secret, salt))
        val hex = salt.joinToString("") { "%02x".format(it) }
        server.envelope = """{"vaultSalt":"$hex","vaultKeyWrapped":"$wrapped"}"""
    }

    /** Turning the phone looks again, and must not change what somebody is copying onto paper. */
    @Test
    fun `a code stays the same until it is written down`() {
        door.look()
        val shown = await<VaultDoor.NewCode>()
        door.look()
        assertEquals(shown, door.door.value)
        assertTrue(server.asked.none { (_, body) -> "enrolVaultKey" in body.str("query").orEmpty() })
        assertNull(storage.agroVaultKey)
    }

    @Test
    fun `the code shown is the one that opens the vault from then on`() {
        door.look()
        val shown = await<VaultDoor.NewCode>()
        door.keepCode()
        await<VaultDoor.Open>()

        val sent = server.asked.single { (_, body) -> "enrolVaultKey" in body.str("query").orEmpty() }
            .second.getValue("variables").jsonObject
        val salt = sent.str("vaultSalt")!!
        assertNotNull(AgroVault.unwrapWithPassphrase(shown.code, salt, sent.str("vaultKeyWrapped")!!))
    }

    @Test
    fun `when another phone was first, its code is asked for`() {
        server.enrolled = false
        door.look()
        await<VaultDoor.NewCode>()
        door.keepCode()
        assertEquals(VaultDoor.Sealed(), await<VaultDoor.Sealed>())
        assertNull(storage.agroVaultKey)
    }

    @Test
    fun `a wrong passphrase is said, and the right one tried next`() {
        seal("maple river stone cloud")
        door.look()
        await<VaultDoor.Sealed>()

        door.unlock("maple river stone")
        val refused = await<VaultDoor.Sealed> { it.failure != null }
        assertEquals(uiText(R.string.vault_unlock_wrong), refused.failure)

        door.unlock("maple river stone cloud")
        await<VaultDoor.Open>()
        assertNotNull(storage.agroVaultKey)
    }
}
