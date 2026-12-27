package com.wander.android.ui.screens.player.face

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.ui.screens.player.lyrics.LaidOutLine
import com.wander.android.ui.screens.player.lyrics.LyricSheet
import com.wander.android.ui.screens.player.lyrics.drawLitLine
import com.wander.android.ui.screens.player.lyrics.drawSungLine
import com.wander.android.ui.screens.player.lyrics.sungAt
import kotlin.math.floor

/**
 * The line at the top of the place and the one after it, with the page at [at] in lines: as the
 * first leaves upwards the next grows into its place, and the one after that comes up small.
 */
internal fun DrawScope.drawRollingLines(sheet: LyricSheet, at: Float, ink: Color, light: (Int) -> LineLight) {
    val first = floor(at).toInt().coerceIn(sheet.lines.indices)
    val gone = (at - first).coerceIn(0f, 1f)
    var top = -gone * sheet.line(first).height
    for (index in first..minOf(first + 2, sheet.lines.lastIndex)) {
        val line = sheet.line(index)
        val ahead = index - first - gone
        val scale = lerp(1f, NEXT_SIZE, ahead.coerceIn(0f, 1f))
        val height = line.height * scale
        val alpha = when (index) {
            first -> (1f - gone * LEAVES).coerceAtLeast(0f)
            else -> roomFor(top + height) * (2f - ahead).coerceIn(0f, 1f)
        }
        if (alpha > 0f) {
            withTransform({
                translate(top = top)
                scale(scale, scale, pivot = Offset.Zero)
            }) { drawLine(line, ink.copy(alpha = ink.alpha * alpha), light(index)) }
        }
        top += height
    }
}

private fun DrawScope.drawLine(line: LaidOutLine, ink: Color, light: LineLight) = when (light) {
    LineLight.ToCome -> drawLitLine(line, ink, lit = 0f)
    LineLight.Whole -> drawLitLine(line, ink, lit = 1f)
    is LineLight.Crossing -> drawSungLine(line, ink, line.sungAt(light.timeMs), loose = 0f)
}

/** 1 where a line that ends at [foot] has its place, nothing for one the place would cut through. */
private fun DrawScope.roomFor(foot: Float): Float = (1f - (foot - size.height) / Fades.toPx()).coerceIn(0f, 1f)

/** Of the size it is sung at. */
private const val NEXT_SIZE = 0.73f

/** Out of sight before it is out of its place. */
private const val LEAVES = 1.6f
private val Fades = 3.dp
