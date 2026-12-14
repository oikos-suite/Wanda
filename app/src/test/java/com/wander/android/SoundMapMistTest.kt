package com.wander.android

import com.wander.android.data.soundmap.SoundMapMist
import com.wander.android.data.soundmap.SoundMapPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundMapMistTest {

    private val grid = SoundMapMist.Grid(columns = 20, rows = 20, insetX = 0f, insetY = 0f)
    private val red = 0xFFFF0000.toInt()
    private val blue = 0xFF0000FF.toInt()

    private fun point(x: Float, y: Float) = SoundMapPoint("t", x, y, hue = 0f, tonal = 1f)

    private fun alpha(pixel: Int) = pixel ushr 24
    private fun red(pixel: Int) = pixel shr 16 and 0xFF
    private fun blue(pixel: Int) = pixel and 0xFF

    @Test
    fun `a song tints its place in its colour and fades away from it`() {
        val pixels = SoundMapMist.pixels(listOf(point(0.25f, 0.75f)), intArrayOf(red), grid, spread = 1.5f)
        val at = pixels[5 * 20 + 5]
        assertTrue(red(at) > 200)
        assertTrue(blue(at) < red(at) / 2)
        assertTrue(alpha(at) > alpha(pixels[5 * 20 + 8]))
        assertEquals(0, pixels[19 * 20 + 19])
    }

    @Test
    fun `where two songs meet their colours blend, still vivid`() {
        val pixels = SoundMapMist.pixels(
            listOf(point(0.275f, 0.5f), point(0.775f, 0.5f)),
            intArrayOf(red, blue),
            grid,
            spread = 4f
        )
        val middle = pixels[10 * 20 + 10]
        assertTrue(kotlin.math.abs(red(middle) - blue(middle)) < 20)
        assertTrue(red(middle) > 120)
    }

    @Test
    fun `the mist is thicker where songs gather`() {
        val crowd = List(6) { point(0.2f, 0.8f) } + point(0.8f, 0.2f)
        val pixels = SoundMapMist.pixels(crowd, IntArray(crowd.size) { red }, grid, spread = 1.5f)
        assertTrue(alpha(pixels[4 * 20 + 4]) > alpha(pixels[16 * 20 + 16]))
    }
}
