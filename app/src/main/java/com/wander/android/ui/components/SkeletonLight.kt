package com.wander.android.ui.components

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Draws a placeholder in [shape], and one band of light crossing the whole screen, of which each
 * placeholder shows the part that falls on it: a page of them reads as one sheet the light passes
 * over, not as so many blinking blocks.
 *
 * They need no shared clock to agree. The band's place comes from the frame's own time and the
 * placeholder's place on the screen, so any two draw the same light in the same frame. Only the
 * draw repeats, with one gradient made once: nothing recomposes, which every placeholder used to
 * do on every frame. With [still], for reduced motion, there is no light and no frame is asked for.
 */
internal fun Modifier.skeletonLight(colors: SkeletonColors, shape: Shape, still: Boolean): Modifier =
    this then SkeletonLightElement(colors, shape, still)

private data class SkeletonLightElement(
    private val colors: SkeletonColors,
    private val shape: Shape,
    private val still: Boolean
) : ModifierNodeElement<SkeletonLightNode>() {
    override fun create() = SkeletonLightNode(colors, shape, still)

    override fun update(node: SkeletonLightNode) = node.update(colors, shape, still)

    override fun InspectorInfo.inspectableProperties() {
        name = "skeletonLight"
        properties["shape"] = shape
    }
}

private class SkeletonLightNode(
    private var colors: SkeletonColors,
    private var shape: Shape,
    private var still: Boolean
) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var place = Offset.Zero
    private var screen = Size.Zero
    private var frameNanos = 0L
    private var band: Brush? = null
    private val outline = Path()
    private var outlined = Size.Unspecified
    private var frames: Job? = null

    override fun onAttach() = follow()

    /** Asks for frames while there is a light to move, and for none otherwise. */
    private fun follow() {
        frames?.cancel()
        if (still) return
        frames = coroutineScope.launch {
            while (true) {
                withInfiniteAnimationFrameNanos { frameNanos = it }
                invalidateDraw()
            }
        }
    }

    fun update(colors: SkeletonColors, shape: Shape, still: Boolean) {
        this.colors = colors
        this.shape = shape
        band = null
        outlined = Size.Unspecified
        if (still != this.still) {
            this.still = still
            follow()
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        place = coordinates.positionInRoot()
        screen = coordinates.findRootCoordinates().size.toSize()
    }

    override fun ContentDrawScope.draw() {
        if (outlined != size) {
            outlined = size
            outline.reset()
            outline.addOutline(shape.createOutline(size, layoutDirection, this))
        }
        drawPath(outline, colors.base)
        if (!still) drawBand()
        drawContent()
    }

    private fun ContentDrawScope.drawBand() {
        val width = BandWidth.toPx()
        val reach = width * (1f + SLANT * SLANT)
        val share = (frameNanos % PERIOD_NANOS) / CROSSING_NANOS
        // Where the band's near edge meets this placeholder's top: further back the lower it sits.
        val travel = screen.width + SLANT * screen.height + reach
        val left = share * travel - reach - place.x - SLANT * place.y
        if (left - SLANT * size.height > size.width || left + reach < 0f) return
        val brush = band ?: Brush.linearGradient(
            colors = listOf(Color.Transparent, colors.light, Color.Transparent),
            start = Offset.Zero,
            end = Offset(width, width * SLANT)
        ).also { band = it }
        clipPath(outline) {
            translate(left = left) { drawRect(brush, topLeft = Offset(-left, 0f), size = size) }
        }
    }
}

private val BandWidth = 180.dp

/** How far the band leans: this many pixels back for each one down. */
private const val SLANT = 0.35f

/** One pass of the light, then a rest before the next. */
private const val CROSSING_NANOS = 1_300_000_000f
private const val PERIOD_NANOS = 1_900_000_000L
