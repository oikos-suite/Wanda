package com.wander.android.data.repository

import android.app.Application
import com.wander.android.core.i18n.FakePhoneLanguage
import com.wander.android.data.sources.agro.KolbxyzServer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.job
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Whose language wins, between the phone's and the one every kolbxyz service follows. */
// Robolectric for android.util.Log; a bare Application, since nothing here needs the app's own startup.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AccountLanguageTest {
    private val server = KolbxyzServer()
    private val phone = FakePhoneLanguage()
    private val scope = CoroutineScope(Dispatchers.IO)
    private val language = AccountLanguage(server.api, phone, scope)

    @Before
    fun pair() =
        server.storage.setAgroCredentials(KolbxyzServer.ADDRESS, "kolb", "token-${System.nanoTime()}", "phone")

    private suspend fun settled() = scope.coroutineContext.job.children.toList().joinAll()

    private suspend fun signIn() {
        language.arrived()
        settled()
    }

    private suspend fun comeBackToWanda() {
        language.keepUp()
        settled()
    }

    private suspend fun choose(tag: String) {
        language.choose(tag)
        settled()
    }

    private fun told(): List<String> = server.asked.map { it.second.toString() }.filter { "chooseLanguage" in it }

    @Test
    fun `whoever signs in finds Wanda in the language of their account`() = runTest {
        phone.tag = "en"
        server.language = "fr"
        signIn()
        assertEquals("fr", phone.tag)
        assertEquals("fr", language.followed.value)
        assertEquals("fr", server.language)
    }

    @Test
    fun `a choice made in Wanda is made for every service`() = runTest {
        server.language = "fr"
        signIn()
        choose("en")
        assertEquals("en", server.language)
        comeBackToWanda()
        assertEquals("en", phone.tag)
    }

    @Test
    fun `a choice made elsewhere arrives when Wanda comes back to the front`() = runTest {
        server.language = "fr"
        signIn()
        server.language = "en"
        comeBackToWanda()
        assertEquals("en", phone.tag)
        assertEquals("en", language.followed.value)
    }

    /** Android has a screen of its own for this, and it names a country too. */
    @Test
    fun `a choice made in the phone's settings counts as one made in Wanda`() = runTest {
        server.language = "en"
        signIn()
        phone.tag = "fr-CA"
        comeBackToWanda()
        assertEquals("fr", server.language)
        assertEquals("fr-CA", phone.tag)
        comeBackToWanda()
        assertEquals(1, told().size)
    }

    @Test
    fun `an account that never chose takes what was chosen here, and nothing from the phone's own`() = runTest {
        signIn()
        assertEquals(null, server.language)
        phone.tag = "fr"
        comeBackToWanda()
        assertEquals("fr", server.language)
    }

    @Test
    fun `a choice made without a network is told later, even before the account was first heard`() = runTest {
        server.language = "fr"
        server.isDown = true
        choose("en")
        assertEquals("en", phone.tag)
        server.isDown = false
        comeBackToWanda()
        assertEquals("en", phone.tag)
        assertEquals("en", server.language)
    }

    @Test
    fun `following the system is for this phone alone, until the account changes`() = runTest {
        server.language = "fr"
        signIn()
        choose("")
        comeBackToWanda()
        assertEquals("", phone.tag)
        assertEquals("fr", server.language)
        server.language = "en"
        comeBackToWanda()
        assertEquals("en", phone.tag)
    }

    @Test
    fun `a language Wanda does not speak changes nothing`() = runTest {
        phone.tag = "en"
        server.language = "ja"
        signIn()
        assertEquals("en", phone.tag)
        assertEquals("ja", server.language)
    }

    @Test
    fun `an account, or a server, that keeps no language leaves the choice on the phone`() = runTest {
        server.takesLanguage = false
        choose("fr")
        server.knowsLanguage = false
        comeBackToWanda()
        server.linkedTo = null
        server.knowsLanguage = true
        comeBackToWanda()
        assertEquals("fr", phone.tag)
        assertEquals(1, told().size)
    }

    @Test
    fun `nobody signed in, nobody asked`() = runTest {
        server.storage.clearAgroCredentials()
        choose("fr")
        assertEquals("fr", phone.tag)
        assertEquals(0, server.asked.size)
    }
}
