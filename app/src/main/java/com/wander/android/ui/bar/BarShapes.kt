package com.wander.android.ui.bar

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Stable
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * The two cards' corners. Together they read as one pill pulled apart in the middle: round on the
 * outside, squarer where they face each other. Alone, each is round all over.
 */
@Stable
internal class BarShapes(motion: BarMotion) {
    val strip: Shape = facing(foot = { motion.dock })
    val dock: Shape = facing(top = { motion.strip })

    private fun facing(top: () -> Float = { 0f }, foot: () -> Float = { 0f }) = object : Shape {
        override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline =
            with(density) {
                val above = lerp(BarOuterCorner, BarInnerCorner, top()).toPx()
                val below = lerp(BarOuterCorner, BarInnerCorner, foot()).toPx()
                RoundedCornerShape(above, above, below, below).createOutline(size, layoutDirection, this)
            }
    }
}

internal val BarOuterCorner = 32.dp
internal val BarInnerCorner = 14.dp
