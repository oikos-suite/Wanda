package com.wander.android.ui.screens.player.lens

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.exp

/** Draws the track through the lens: tall and spread out under the finger, small towards its ends. */
@Immutable
internal class LensPainter(
    private val played: Color,
    private val toCome: Color,
    private val refrain: Color,
    private val playhead: Color,
    /** How far the track stands in from this node's ends at rest. */
    private val inset: Dp
) {
    /** [marks] at [strength], over the seek bar's place and well past it above and below. */
    fun DrawScope.paint(lens: SeekLens, marks: LensMarks, strength: Float, mirrored: Boolean) =
        scale(scaleX = if (mirrored) -1f else 1f, scaleY = 1f) {
            val open = lens.open
            val opened = open.coerceAtMost(1f)
            val focus = lens.focus
            val power = open * (POWER + lens.fineness * POWER_FINE)
            val left = lerp(inset.toPx(), -LensOverhang.toPx(), open)
            val width = size.width - 2 * left
            val tallest = lerp(RestReach.toPx(), LensReach.toPx(), open)
            val step = 1f / (marks.count - 1).coerceAtLeast(1)
            for (index in 0 until marks.count) {
                val at = index * step
                val gap = width * (
                    throughLens((at + step / 2).coerceAtMost(1f), focus, power) -
                        throughLens((at - step / 2).coerceAtLeast(0f), focus, power)
                    )
                val room = ((gap * marks.ranks[index]).toDp() - LeastRoom) / RoomToShow
                if (room <= 0f) continue
                val x = left + width * throughLens(at, focus, power)
                val away = (x - left - width * focus) / NearReach.toPx()
                val near = exp(-away * away)
                val reach = marks.heights[index] * tallest * lerp(1f, lerp(FAR_HEIGHT, 1f, near), opened)
                val bar = Size(
                    width = (gap * BAR_SHARE).coerceIn(ThinBar.toPx(), WideBar.toPx()),
                    height = 2 * reach.coerceAtLeast(LeastReach.toPx())
                )
                val color = when {
                    marks.inRefrain[index] -> refrain
                    at <= focus -> played
                    else -> toCome
                }
                val light = when {
                    at <= focus -> 1f
                    marks.inRefrain[index] -> REFRAIN_TO_COME
                    else -> TO_COME
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x - bar.width / 2, center.y - bar.height / 2),
                    size = bar,
                    cornerRadius = CornerRadius(bar.width / 2),
                    alpha = strength * room.coerceAtMost(1f) * light * lerp(1f, lerp(FAR_LIGHT, 1f, near), opened)
                )
            }
        }

    fun DrawScope.paintPlayhead(lens: SeekLens, strength: Float, mirrored: Boolean) {
        val left = lerp(inset.toPx(), -LensOverhang.toPx(), lens.open)
        val along = left + (size.width - 2 * left) * lens.focus
        val x = if (mirrored) size.width - along else along
        val head = Size(PlayheadWidth.toPx(), 2 * lerp(RestHead.toPx(), LensHead.toPx(), lens.open))
        drawRoundRect(
            color = playhead,
            topLeft = Offset(x - head.width / 2, center.y - head.height / 2),
            size = head,
            cornerRadius = CornerRadius(head.width / 2),
            alpha = strength
        )
    }
}

private const val POWER = 3f
private const val POWER_FINE = 0.9f

/** Past the seek bar's own ends, nearly to the screen's. */
private val LensOverhang = 10.dp
private val RestReach = 17.dp
private val LensReach = 84.dp
private val NearReach = 95.dp
private const val FAR_HEIGHT = 0.45f
private const val FAR_LIGHT = 0.5f

/** A mark comes up as the lens gives it more than [LeastRoom], and is whole [RoomToShow] later. */
private val LeastRoom = 2.4.dp
private val RoomToShow = 1.8.dp
private const val BAR_SHARE = 0.6f
private val ThinBar = 1.7.dp
private val WideBar = 4.dp
private val LeastReach = 1.5.dp
private const val TO_COME = 0.4f
private const val REFRAIN_TO_COME = 0.6f
private val PlayheadWidth = 4.dp
private val RestHead = 22.dp
private val LensHead = 104.dp
