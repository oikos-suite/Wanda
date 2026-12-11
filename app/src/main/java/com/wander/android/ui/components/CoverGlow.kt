package com.wander.android.ui.components

import android.graphics.Matrix
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RadialGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush

/**
 * The glow a menu sheet takes from its cover: the cover's own colour, strongest at the top edge a
 * little in from the left, where the cover sits, and gone well before the far corner — an ellipse
 * as wide as the sheet and a bit more, and a little over half as tall.
 */
internal class CoverGlow(private val color: Color) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val center = Offset(size.width * GLOW_X, 0f)
        val across = size.width * GLOW_WIDTH
        val down = size.height * GLOW_HEIGHT
        return RadialGradientShader(
            center = center,
            radius = across,
            colors = listOf(color, Color.Transparent),
            colorStops = listOf(0f, GLOW_END)
        ).apply {
            setLocalMatrix(Matrix().apply { setScale(1f, down / across, center.x, center.y) })
        }
    }

    override fun equals(other: Any?): Boolean = other is CoverGlow && other.color == color

    override fun hashCode(): Int = color.hashCode()
}

/** How strong the glow is at its heart: the cover's colour at half strength. */
internal const val GLOW_ALPHA = 0.5f

private const val GLOW_X = 0.15f
private const val GLOW_WIDTH = 1.2f
private const val GLOW_HEIGHT = 0.6f
private const val GLOW_END = 0.7f
