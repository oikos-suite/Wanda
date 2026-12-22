package com.wander.android.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Fades the last [FadeWidth] of a single line that is wider than its place, and leaves one that
 * fits untouched: a line drawn in full has no end to soften, and a layer to draw it in would be
 * work for nothing.
 */
internal fun Modifier.fadeWhenCut(): Modifier = this then FadeWhenCutElement

private data object FadeWhenCutElement : ModifierNodeElement<FadeWhenCutNode>() {
    override fun create() = FadeWhenCutNode()
    override fun update(node: FadeWhenCutNode) = Unit
}

private class FadeWhenCutNode : Modifier.Node(), LayoutModifierNode, DrawModifierNode {
    private var cut = false
    private val layer = Paint()

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        cut = constraints.hasBoundedWidth && measurable.maxIntrinsicWidth(constraints.maxHeight) > constraints.maxWidth
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

    override fun ContentDrawScope.draw() {
        if (!cut) {
            drawContent()
            return
        }
        val fade = FadeWidth.toPx().coerceAtMost(size.width / 2)
        val brush = if (layoutDirection == LayoutDirection.Ltr) {
            Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - fade, size.width)
        } else {
            Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, fade)
        }
        drawIntoCanvas { canvas ->
            canvas.saveLayer(Rect(0f, 0f, size.width, size.height), layer)
            drawContent()
            drawRect(brush, blendMode = BlendMode.DstIn)
            canvas.restore()
        }
    }
}

private val FadeWidth = 24.dp
