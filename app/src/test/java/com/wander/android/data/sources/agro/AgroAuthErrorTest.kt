package com.wander.android.data.sources.agro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the server says it wants next has to survive as a type: each one opens a different door. */
class AgroAuthErrorTest {

    @Test
    fun `a device from before kolbxyz is sent to sign in, not told to wait`() {
        val error = AgroAuthError.of(403, "This server signs in with kolbxyz now.", code = "LINK_FIRST")
        assertTrue(error is AgroAuthError.LinkFirst)
    }

    @Test
    fun `a passphrase that no longer signs in points to kolbxyz`() {
        val error = AgroAuthError.of(401, "This account signs in with kolbxyz.", code = "SIGN_IN_WITH_KOLBXYZ")
        assertTrue(error is AgroAuthError.SignInWithKolbxyz)
    }

    @Test
    fun `a sign-in that ran out is started again`() {
        assertTrue(AgroAuthError.of(400, null, code = "start_again") is AgroAuthError.StartAgain)
    }

    @Test
    fun `an unknown code falls back on the status`() {
        assertTrue(AgroAuthError.of(403, "x", code = "NOT_ACTIVE") is AgroAuthError.NotActive)
        assertTrue(AgroAuthError.of(429, null, code = "too_many") is AgroAuthError.RateLimited)
        assertEquals("x", AgroAuthError.of(500, "x", code = "broken").message)
    }
}
