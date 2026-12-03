package com.wander.android.ui.screens.player.relief

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Draws the relief in the theme's colours: the bars', the refrains', and the playhead's. */
@Immutable
internal class ReliefPainter(private val bar: Color, private val refrain: Color, private val playhead: Color) {

    /**
     * One bar per entry of [heights], in full up to [played] (0 to 1) and dim past it, the
     * refrains' bars ([sung]) in their own colour with a short tick where each one [starts], and
     * the playhead across the whole height. [mirrored] lays it out right to left.
     */
    fun DrawScope.paint(
        heights: FloatArray,
        sung: BooleanArray,
        starts: List<Float>,
        played: Float,
        mirrored: Boolean
    ) = scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f) {
        val count = heights.size
        val pitch = size.width / count.coerceAtLeast(1)
        val gap = BarGap.toPx()
        val floor = MinBar.toPx()
        val room = size.height - TickRoom.toPx()
        val corner = CornerRadius(BarCorner.toPx())
        for (index in 0 until count) {
            val height = max(floor, heights[index] * room)
            val alpha = when {
                (index + HALF) / count <= played -> 1f
                sung[index] -> UNPLAYED_REFRAIN_ALPHA
                else -> UNPLAYED_ALPHA
            }
            drawRoundRect(
                color = if (sung[index]) refrain else bar,
                topLeft = Offset(index * pitch + gap / 2, size.height - height),
                size = Size(pitch - gap, height),
                cornerRadius = corner,
                alpha = alpha
            )
        }
        val tick = Size(TickWidth.toPx(), TickHeight.toPx())
        starts.forEach { start -> drawRect(refrain, topLeft = Offset(start * size.width, 0f), size = tick) }
        val line = PlayheadWidth.toPx()
        drawRect(
            color = playhead,
            topLeft = Offset(played * size.width - line / 2, 0f),
            size = Size(line, size.height)
        )
    }
}

/** How far apart the bars are drawn, centre to centre, and the gap left between two of them. */
internal val BarPitch = 5.dp
private val BarGap = 2.dp
private val BarCorner = 1.5.dp

/** The shortest a bar gets, so silence still reads as part of the track rather than a hole. */
private val MinBar = 3.dp

/** Kept clear above the tallest bar for the refrain ticks. */
private val TickRoom = 6.dp
private val TickWidth = 1.dp
private val TickHeight = 4.dp
private val PlayheadWidth = 2.dp

private const val HALF = 0.5f
private const val UNPLAYED_ALPHA = 0.2f
private const val UNPLAYED_REFRAIN_ALPHA = 0.32f
