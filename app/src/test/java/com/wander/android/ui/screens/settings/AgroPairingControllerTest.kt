package com.wander.android.ui.screens.settings

import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.data.sources.agro.AgroAuthError
import com.wander.android.data.sources.agro.AgroClient
import com.wander.android.data.sources.agro.KolbxyzServer
import com.wander.android.data.sources.agro.KolbxyzServer.Companion.ADDRESS
import com.wander.android.data.sources.agro.NoContext
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** What the pairing dialog is told, from asking the server to being signed in. */
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class AgroPairingControllerTest {
    private val server = KolbxyzServer()
    private val storage = server.storage
    private val controller = AgroPairingController(
        agroClient = AgroClient(server.graphQl, server.registrar, server.pairing),
        agroLogin = server.login,
        kolbxyz = server.api,
        kolbxyzSignIn = server.signIn,
        secureStorage = storage,
        context = NoContext
    )

    @Before
    fun nameTheDevice() {
        storage.setAgroDevicePetname("Pixel 9")
    }

    private fun begin(): String = Url(controller.startKolbxyz(ADDRESS)!!).parameters["state"]!!

    @Test
    fun `the default server is asked first, and the one paired after that`() = runTest {
        controller.askForKolbxyz()
        assertEquals(KolbxyzOffer.Offered(AgroClient.DEFAULT_SERVER_URL), controller.kolbxyzOffer.value)

        storage.setAgroCredentials(ADDRESS, "kolb", "token-${System.nanoTime()}", "phone")
        controller.askForKolbxyz()
        assertEquals(KolbxyzOffer.Offered(ADDRESS), controller.kolbxyzOffer.value)
    }

    @Test
    fun `a server that keeps its own accounts, or does not answer, is signed in to by typing`() = runTest {
        server.config = HttpStatusCode.OK to """{"enabled":false}"""
        controller.askForKolbxyz()
        assertEquals(KolbxyzOffer.None, controller.kolbxyzOffer.value)

        server.config = HttpStatusCode.BadGateway to ""
        controller.askForKolbxyz()
        assertEquals(KolbxyzOffer.None, controller.kolbxyzOffer.value)
    }

    @Test
    fun `coming back from the browser says who is signed in, by their kolbxyz name`() = runTest {
        val state = begin()
        assertEquals(AgroPairingState.InBrowser, controller.state.value)

        assertTrue(controller.finishKolbxyz("code", state, error = null))
        assertEquals(AgroPairingState.Paired("Kolb", "Pixel 9", withKolbxyz = true), controller.state.value)
    }

    @Test
    fun `saying no in the browser is said back`() = runTest {
        assertTrue(controller.finishKolbxyz(null, begin(), error = "cancelled"))
        val failed = controller.state.value as AgroPairingState.Failed
        assertTrue(failed.error is AgroAuthError.Cancelled)
    }

    /** Any app and any page can open the address Wanda comes back by. */
    @Test
    fun `an answer to something nobody asked changes nothing`() = runTest {
        assertFalse(controller.finishKolbxyz("code", "state", error = null))
        assertEquals(AgroPairingState.Idle, controller.state.value)

        begin()
        assertFalse(controller.finishKolbxyz("code", "state", error = null))
        assertEquals(AgroPairingState.InBrowser, controller.state.value)
    }

    @Test
    fun `closing the dialog gives up the sign-in`() = runTest {
        val state = begin()
        controller.reset()
        assertFalse(controller.finishKolbxyz("code", state, error = null))
    }

    @Test
    fun `an address that is not one is said to be unreachable`() {
        assertNull(controller.startKolbxyz("ftp://agro.test"))
        val failed = controller.state.value as AgroPairingState.Failed
        assertTrue(failed.error is AgroAuthError.Unreachable)
    }
}
