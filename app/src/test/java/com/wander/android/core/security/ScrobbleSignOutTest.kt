package com.wander.android.core.security

import com.wander.android.data.sources.scrobble.RefusedCredential
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A service signing the device out is remembered apart from the user signing out. */
class ScrobbleSignOutTest {

    @Test
    fun aServiceSignOutKeepsItsReasonAcrossRestarts() {
        val prefs = FakeSharedPreferences()
        SecureScrobblePreferences(prefs).apply {
            connectLastFm("me", "session")
            disconnectLastFm("Invalid session key")
        }
        val reopened = SecureScrobblePreferences(prefs)
        assertEquals("Invalid session key", reopened.lastFmSignedOut)
        assertNull(reopened.lastFmSession)
    }

    /** A key refused by Last.fm is not something signing in again fixes, so it is told apart. */
    @Test
    fun aRefusedKeyIsRememberedAsOneUntilTheNextSignIn() {
        val prefs = FakeSharedPreferences()
        SecureScrobblePreferences(prefs).disconnectLastFm("Invalid API key", RefusedCredential.API_KEY)

        val reopened = SecureScrobblePreferences(prefs)
        assertEquals(RefusedCredential.API_KEY, reopened.lastFmRefused)

        reopened.connectLastFm("me", "session")
        reopened.disconnectLastFm("Invalid session key")
        assertEquals(RefusedCredential.SIGN_IN, reopened.lastFmRefused)
    }

    @Test
    fun connectingAgainClearsTheReason() {
        val scrobbling = SecureScrobblePreferences(FakeSharedPreferences())
        scrobbling.disconnectListenBrainz("revoked")
        scrobbling.connectListenBrainz("me", "token")
        assertNull(scrobbling.listenBrainzSignedOut)
    }

    @Test
    fun theUsersOwnSignOutLeavesNoReason() {
        val scrobbling = SecureScrobblePreferences(FakeSharedPreferences())
        scrobbling.disconnectLastFm("Invalid session key")
        scrobbling.disconnectLastFm()
        assertNull(scrobbling.lastFmSignedOut)
    }
}
