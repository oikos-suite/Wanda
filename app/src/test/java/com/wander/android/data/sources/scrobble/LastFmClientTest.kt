package com.wander.android.data.sources.scrobble

import com.wander.android.R
import com.wander.android.core.database.dao.PendingScrobble
import com.wander.android.core.network.userReason
import com.wander.android.core.text.uiText
import com.wander.android.data.sources.scrobble.LastFmClient.LastFmError
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** What Last.fm's refusals are taken to mean, and what the user is told about them. */
class LastFmClientTest {
    private val server = LastFmServer()
    private val plays = listOf(PendingScrobble(1, 1_000_000L, "Jóga", "Björk", null, null, 305_000L))

    private suspend fun outcomeOf(code: Int): ScrobbleOutcome {
        server.refuse(code)
        return server.client.scrobble("session", plays)
    }

    private suspend fun signInFailure() = server.client.beginSignIn().exceptionOrNull()?.userReason()

    @Test
    fun aRefusedKeyIsToldApartFromALapsedSession() = runTest {
        assertEquals(ScrobbleOutcome.Unauthorized("refused with 10", RefusedCredential.API_KEY), outcomeOf(10))
        assertEquals(ScrobbleOutcome.Unauthorized("refused with 26", RefusedCredential.API_KEY), outcomeOf(26))
        assertEquals(ScrobbleOutcome.Unauthorized("refused with 9", RefusedCredential.SIGN_IN), outcomeOf(9))
    }

    /** Signing in with one's own key: the subscription is named for the key, not for its secret. */
    @Test
    fun aSignInSaysWhichOfTheTwoWasRefused() = runTest {
        server.refuse(10)
        assertEquals(uiText(R.string.reason_lastfm_key_refused), signInFailure())
        server.refuse(13)
        assertEquals(uiText(R.string.reason_lastfm_secret_refused), signInFailure())
    }

    /** Whoever uses a build with a key of its own has no key to check and no subscription to take. */
    @Test
    fun aShippedKeyIsNotTheUsersToFix() {
        for (code in listOf(10, 26)) {
            val shipped = LastFmError(code, "refused", appKeyShipped = true)
            assertEquals(uiText(R.string.reason_lastfm_app_key_refused), shipped.userReason())
        }
    }
}
