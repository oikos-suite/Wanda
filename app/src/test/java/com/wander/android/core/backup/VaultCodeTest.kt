package com.wander.android.core.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The code is copied by hand onto paper and typed back months later, on another phone. */
class VaultCodeTest {

    @Test
    fun `a code is five groups of four, with nothing that reads two ways`() {
        repeat(200) {
            val code = VaultCode.new()
            assertTrue(code, Regex("[0-9A-HJKMNP-TV-Z]{4}(-[0-9A-HJKMNP-TV-Z]{4}){4}").matches(code))
        }
    }

    @Test
    fun `no two codes are the same`() {
        assertNotEquals(VaultCode.new(), VaultCode.new())
    }

    @Test
    fun `a code is recognised however it is typed`() {
        val code = "K7QF-2M9X-0A1B-3CDE-4GHJ"
        assertEquals(code, VaultCode.read("K7QF-2M9X-0A1B-3CDE-4GHJ"))
        assertEquals(code, VaultCode.read(" k7qf 2m9x 0a1b 3cde 4ghj "))
        assertEquals(code, VaultCode.read("k7qf2m9xoaib3cde4ghj"))
        assertEquals(code, VaultCode.read("K7QF–2M9X–OALB–3CDE–4GHJ"))
    }

    @Test
    fun `anything else is not a code`() {
        assertNull(VaultCode.read("maple river stone"))
        assertNull(VaultCode.read("K7QF-2M9X-0A1B-3CDE"))
        assertNull(VaultCode.read("K7QF-2M9X-0A1B-3CDE-4GHJ-5"))
        assertNull(VaultCode.read("K7QF-2M9X-0A1B-3CDE-4GH!"))
    }
}
