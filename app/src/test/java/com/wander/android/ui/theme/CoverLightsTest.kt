package com.wander.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CoverLightsTest {
    @Test
    fun `white words read on any cover, a white one included`() {
        for (cover in listOf(Color.White, Color.Yellow, Color.Cyan, Color(0xFFFFE08A), Color.Black)) {
            val lit = coverLightsOf(listOf(Tint(cover, 1f)))
            for (light in lit.lights + lit.ground) {
                // As drawn: under the veil the light is seen through.
                val seen = Color.Black.copy(alpha = 0.3f).compositeOver(light)
                assertTrue("$cover", WHITE / (seen.luminance() + FLARE) > READABLE)
            }
        }
    }

    @Test
    fun `one hue shines once, whatever its shades, and greys stay out of a colourful cover`() {
        val lights = coverLightsOf(
            listOf(
                Tint(Color.Gray, 500f),
                Tint(Color(0xFF8A1010), 90f),
                Tint(Color(0xFF9A2010), 80f),
                Tint(Color(0xFF10108A), 40f)
            )
        ).lights
        assertEquals(2, lights.distinct().size)
        assertTrue(lights[0].red > lights[0].blue && lights[1].blue > lights[1].red)
    }

    @Test
    fun `a cover with no colour is lit by its greys`() {
        for (light in coverLightsOf(listOf(Tint(Color.White, 1f), Tint(Color.DarkGray, 9f))).lights) {
            assertEquals(light.red, light.blue, 0.01f)
        }
    }

    private companion object {
        const val FLARE = 0.05f
        const val WHITE = 1.05f
        const val READABLE = 4.5f
    }
}
