package com.wander.android.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.min

/** One of a picture's colours, and how much of the picture it is. */
internal class Tint(val color: Color, val amount: Float) {
    private val hsl = FloatArray(HSL).also { ColorUtils.colorToHSL(color.toArgb(), it) }
    val chroma = maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)

    /** In degrees round the wheel. */
    fun hueApartFrom(other: Tint): Float = abs(hsl[0] - other.hsl[0]).let { min(it, FULL_TURN - it) }

    private companion object {
        const val HSL = 3
        const val FULL_TURN = 360f
    }
}
