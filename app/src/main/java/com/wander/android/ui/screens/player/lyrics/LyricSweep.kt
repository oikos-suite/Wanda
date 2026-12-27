package com.wander.android.ui.screens.player.lyrics

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.PI
import kotlin.math.sin

/** A whole line in one light: [lit] is 0 for one still to come, 1 for one that has been sung. */
internal fun DrawScope.drawLitLine(line: LaidOutLine, lit: Float) {
    drawText(line.text, color = Color.White.copy(alpha = lerp(TO_COME, 1f, lit)))
}

/**
 * The line being sung: the light crosses the word the voice is on, which lifts a little as it does.
 * [loose] evens the line out while the page is being dragged.
 */
internal fun DrawScope.drawSungLine(line: LaidOutLine, sung: Sung?, loose: Float) {
    if (sung == null) return drawLitLine(line, loose)
    val word = sung.word
    val text = line.text
    if (word.start > 0) {
        clipPath(text.getPathForRange(0, word.start)) { drawText(text, color = Color.White) }
    }
    val length = text.layoutInput.text.length
    if (word.end < length) {
        clipPath(text.getPathForRange(word.end, length)) { drawLitLine(line, loose) }
    }
    val lift = LIFT.toPx() * sin(sung.amount * PI.toFloat()) * (1f - loose)
    translate(top = -lift) {
        clipPath(text.getPathForRange(word.start, word.end)) {
            // Whole: left out, the text keeps the see-through of whatever was drawn with it last.
            drawText(text, brush = line.lightAcross(word, lerp(sung.amount, 1f, loose)), alpha = 1f)
        }
    }
}

/** A soft edge of light [amount] of the way across [word], in the direction it reads. */
private fun LaidOutLine.lightAcross(word: PlacedWord, amount: Float): Brush {
    val first = text.getBoundingBox(word.start)
    val last = text.getBoundingBox(word.end - 1)
    val isRtl = text.getBidiRunDirection(word.start) == ResolvedTextDirection.Rtl
    val from = if (isRtl) first.right else first.left
    val across = (if (isRtl) last.left else last.right) - from
    val edge = amount * (1f + SOFT_EDGE)
    val lit = from + across * (edge - SOFT_EDGE)
    val unlit = from + across * edge
    val colors = listOf(Color.White, Color.White.copy(alpha = TO_COME))
    return if (isRtl) {
        Brush.horizontalGradient(colors.reversed(), startX = unlit, endX = lit)
    } else {
        Brush.horizontalGradient(colors, startX = lit, endX = unlit)
    }
}

/** How much of its light a word still to come has. */
private const val TO_COME = 0.5f

/** Of a word's width. */
private const val SOFT_EDGE = 0.3f
private val LIFT = 4.dp
