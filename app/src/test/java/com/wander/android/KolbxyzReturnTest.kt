package com.wander.android

import android.net.Uri
import com.wander.android.core.database.KeystoreRobolectricRunner
import com.wander.android.core.i18n.FakePhoneLanguage
import com.wander.android.data.repository.AccountLanguage
import com.wander.android.data.sources.agro.AgroClient
import com.wander.android.data.sources.agro.KolbxyzServer
import com.wander.android.data.sources.agro.NoContext
import com.wander.android.ui.navigation.DeepLinkRouter
import com.wander.android.ui.navigation.SYNC_SETTINGS
import com.wander.android.ui.screens.settings.AgroPairingController
import com.wander.android.ui.screens.settings.AgroPairingState
import io.ktor.http.Url
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** `wanda://agro`, opened by the browser at the end of a kolbxyz sign-in. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(KeystoreRobolectricRunner::class)
@Config(sdk = [35])
class KolbxyzReturnTest {
    private val server = KolbxyzServer()
    private val router = DeepLinkRouter()
    private val phone = FakePhoneLanguage(tag = "en")
    private val language = AccountLanguage(server.api, phone, CoroutineScope(Dispatchers.Unconfined))

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        server.storage.setAgroDevicePetname("Pixel 9")
    }

    @After
    fun letMainGo() = Dispatchers.resetMain()

    /** What Android builds afresh when it had ended the app: the storage is all that is left. */
    private fun controller() = AgroPairingController(
        AgroClient(server.graphQl, server.registrar, server.pairing),
        server.login,
        server.api,
        server.signIn,
        server.storage,
        NoContext
    )

    private fun AgroPairingController.begin(): String =
        Url(startKolbxyz(KolbxyzServer.ADDRESS)!!).parameters["state"]!!

    private fun AgroPairingController.awaitPaired() = runBlocking { state.first { it is AgroPairingState.Paired } }

    @Test
    fun `the dialog that was left open answers where it is`() {
        val pairing = controller()
        val state = pairing.begin()
        KolbxyzReturn(pairing, router, language).open(Uri.parse("wanda://agro?code=abc&state=$state"))
        pairing.awaitPaired()
        assertEquals(emptyList<String>(), router.routes.replayCache)
    }

    @Test
    fun `an app that was ended meanwhile opens its settings to answer`() {
        val state = controller().begin()
        val pairing = controller()
        KolbxyzReturn(pairing, router, language).open(Uri.parse("wanda://agro?code=abc&state=$state"))
        pairing.awaitPaired()
        assertEquals(SYNC_SETTINGS, runBlocking { router.routes.first() })
    }

    @Test
    fun `whoever signs in finds Wanda in the language of their account`() {
        server.language = "fr"
        val pairing = controller()
        val state = pairing.begin()
        KolbxyzReturn(pairing, router, language).open(Uri.parse("wanda://agro?code=abc&state=$state"))
        assertEquals("fr", runBlocking { language.followed.first { it.isNotEmpty() } })
        assertEquals("fr", phone.tag)
    }

    @Test
    fun `a link nobody asked for goes nowhere`() {
        val pairing = controller()
        listOf("wanda://agro", "wanda://agro?code=abc&state=made-up").forEach {
            KolbxyzReturn(pairing, router, language).open(Uri.parse(it))
        }
        assertEquals(AgroPairingState.Idle, pairing.state.value)
        assertEquals(emptyList<String>(), router.routes.replayCache)
    }
}
