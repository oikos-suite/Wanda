package com.wander.android.ui.screens.library

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CatalogueRefreshGateTest {

    @Test
    fun `a restored backup has the library read its sources again`() {
        CatalogueRefreshGate.reopen()
        val seen = CatalogueRefreshGate.reopened.value
        assertTrue(CatalogueRefreshGate.due())
        assertFalse("a second visit soon after fetches nothing", CatalogueRefreshGate.due())

        CatalogueRefreshGate.reopen()

        assertTrue(CatalogueRefreshGate.due())
        assertEquals("an open library hears of it", seen + 1, CatalogueRefreshGate.reopened.value)
    }
}
