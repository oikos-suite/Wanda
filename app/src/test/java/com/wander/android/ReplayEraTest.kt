package com.wander.android

import com.wander.android.data.replay.ReplayEntry
import com.wander.android.data.replay.ReplayEra
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The decades the year's songs came from, and the year in the middle of them. */
class ReplayEraTest {

    @Test
    fun `decades and the median weigh songs by their plays`() {
        val dated = listOf(1994 to 10L, 1999 to 5L, 2004 to 40L, 2011 to 5L, 2023 to 10L)
        assertEquals(
            listOf(ReplayEntry("1990", 15), ReplayEntry("2000", 40), ReplayEntry("2010", 5), ReplayEntry("2020", 10)),
            ReplayEra.decadesOf(dated)
        )
        assertEquals(2004, ReplayEra.medianOf(dated))
    }

    @Test
    fun `too few dated songs make no era`() {
        val dated = listOf(1994 to 10L, 2004 to 40L)
        assertTrue(ReplayEra.decadesOf(dated).isEmpty())
        assertNull(ReplayEra.medianOf(dated))
    }
}
