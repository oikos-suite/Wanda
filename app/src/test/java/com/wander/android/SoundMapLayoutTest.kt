package com.wander.android

import com.wander.android.core.database.dao.SoundMapRow
import com.wander.android.data.soundmap.SoundMapLayout
import com.wander.android.data.soundmap.SoundMapPoint
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class SoundMapLayoutTest {

    private fun row(id: String, tempo: Float, energy: Float, keyX: Float = 1f, keyY: Float = 0f) =
        SoundMapRow(id, tempo, energy, keyX, keyY)

    @Test
    fun `axes are ranks, so a crowded middle still fills the card`() {
        val points = SoundMapLayout.place(
            listOf(row("a", 0.50f, 0.1f), row("b", 0.51f, 0.2f), row("c", 0.52f, 0.9f))
        )
        assertEquals(listOf(0f, 0.5f, 1f), points.map { it.x })
        assertEquals(listOf(0f, 0.5f, 1f), points.map { it.y })
    }

    @Test
    fun `equal values share one rank`() {
        val ranks = SoundMapLayout.ranks(listOf(1f, 5f, 5f, 3f, 3f))
        assertArrayEquals(floatArrayOf(0f, 0.875f, 0.875f, 0.375f, 0.375f), ranks, 1e-6f)
        assertArrayEquals(floatArrayOf(0.5f), SoundMapLayout.ranks(listOf(7f)), 0f)
    }

    @Test
    fun `keys a fifth apart get neighbouring hues, and no key is colourless`() {
        val points = SoundMapLayout.place(
            listOf(row("c", 0f, 0f, 1f, 0f), row("g", 1f, 1f, 0.866f, 0.5f), row("x", 0.5f, 0.5f, 0f, 0f))
        )
        assertEquals(0f, points[0].hue, 0.01f)
        assertEquals(30f, points[1].hue, 0.1f)
        assertEquals(0f, points[2].tonal, 0f)
    }

    @Test
    fun `the finger picks the nearest song and its corner starts with it`() {
        val points = listOf(
            SoundMapPoint("slow-calm", 0f, 0f, 0f, 1f),
            SoundMapPoint("mid", 0.5f, 0.5f, 0f, 1f),
            SoundMapPoint("fast-loud", 1f, 1f, 0f, 1f),
            SoundMapPoint("near-mid", 0.6f, 0.55f, 0f, 1f)
        )
        assertEquals(2, SoundMapLayout.nearest(points, 0.95f, 0.95f, aspect = 1.2f))
        assertEquals(listOf("mid", "near-mid", "slow-calm"), SoundMapLayout.around(points, 1, 3))
        assertEquals(-1, SoundMapLayout.nearest(emptyList(), 0.5f, 0.5f, 1f))
        assertEquals(emptyList<String>(), SoundMapLayout.around(points, 9, 3))
    }
}
