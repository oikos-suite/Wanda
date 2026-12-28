package com.wander.android.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a cover may do to the app's colours: any of them, as long as the screen stays readable. */
class CoverTintingTest {
    /** Near black, navy, dark red, a full yellow, a pale pink, a mid grey and white. */
    private val covers = listOf(
        Color(0xFF0A0A0A), Color(0xFF1F3355), Color(0xFF5A0F18), Color(0xFFFFD400),
        Color(0xFFF3C6D3), Color(0xFF808080), Color(0xFFFFFFFF)
    )

    private fun onLight(seed: Color): ColorScheme = lightColorScheme().tintedByCover(seed, dark = false)

    @Test
    fun theQuieterButtonsStayPaleOnALightScreen() {
        covers.forEach { seed ->
            val scheme = onLight(seed)
            listOf(scheme.primaryContainer, scheme.secondaryContainer, scheme.tertiaryContainer).forEach {
                assertTrue("$it from $seed", it.luminance() > PALE)
            }
        }
    }

    @Test
    fun theirTextReads() {
        covers.forEach { seed ->
            val scheme = onLight(seed)
            listOf(
                scheme.primaryContainer to scheme.onPrimaryContainer,
                scheme.secondaryContainer to scheme.onSecondaryContainer,
                scheme.tertiaryContainer to scheme.onTertiaryContainer,
                scheme.primary to scheme.onPrimary
            ).forEach { (ground, text) ->
                assertTrue("$text on $ground from $seed", contrast(ground, text) >= BODY_TEXT)
            }
        }
    }

    @Test
    fun thePlayerReadsOnAnyCoversOwnColour() {
        covers.forEach { seed ->
            listOf(true, false).forEach { dark ->
                val base = if (dark) darkColorScheme() else lightColorScheme()
                val scheme = base.tintedByCover(seed, dark).onCoverGround(seed, dark)
                listOf(scheme.background, scheme.surfaceContainerHigh).forEach { ground ->
                    listOf(scheme.onSurface, scheme.onSurfaceVariant, scheme.primary).forEach {
                        assertTrue("$it on $ground from $seed, dark $dark", contrast(ground, it) >= BODY_TEXT)
                    }
                }
                assertTrue("button from $seed", contrast(scheme.primary, scheme.onPrimary) >= BODY_TEXT)
            }
        }
    }

    private fun contrast(a: Color, b: Color): Float {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private companion object {
        const val PALE = 0.5f

        /** WCAG AA. */
        const val BODY_TEXT = 4.5f
    }
}
