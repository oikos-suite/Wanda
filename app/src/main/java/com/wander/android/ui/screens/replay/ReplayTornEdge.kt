package com.wander.android.ui.screens.replay

import androidx.compose.foundation.shape.GenericShape

/**
 * A slip of paper torn off a till roll: straight sides, a row of small teeth along the top and
 * the bottom. The teeth keep one size whatever the slip's width, so a wide phone gets more of
 * them rather than bigger ones.
 */
internal val TornEdgeShape = GenericShape { size, _ ->
    val teeth = (size.width / TOOTH_WIDTH_PX).toInt().coerceAtLeast(MIN_TEETH)
    val step = size.width / teeth
    val depth = step / 2

    moveTo(0f, depth)
    for (tooth in 0 until teeth) {
        lineTo(tooth * step + step / 2, 0f)
        lineTo((tooth + 1) * step, depth)
    }
    lineTo(size.width, size.height - depth)
    for (tooth in teeth - 1 downTo 0) {
        lineTo(tooth * step + step / 2, size.height)
        lineTo(tooth * step, size.height - depth)
    }
    close()
}

/** In pixels, since a shape is handed only a size; about 8dp on a typical phone. */
private const val TOOTH_WIDTH_PX = 24f
private const val MIN_TEETH = 8
