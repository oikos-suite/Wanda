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

/** A whole line of [ink] in one light: [lit] is 0 for one still to come, 1 for one that has been sung. */
internal fun DrawScope.drawLitLine(line: LaidOutLine, ink: Color, lit: Float) {
    drawText(line.text, color = ink.dimmed(lerp(TO_COME, 1f, lit)))
}

/**
 * The line being sung: the light crosses the word the voice is on, syllable by syllable where those
 * are timed, and the word lifts a little as it does.
 * [loose] evens the line out while the page is being dragged.
 */
internal fun DrawScope.drawSungLine(line: LaidOutLine, ink: Color, sung: Sung?, loose: Float) {
    if (sung == null) return drawLitLine(line, ink, loose)
    val word = sung.whole
    val text = line.text
    if (word.start > 0) {
        clipPath(text.getPathForRange(0, word.start)) { drawText(text, color = ink) }
    }
    val length = text.layoutInput.text.length
    if (word.end < length) {
        clipPath(text.getPathForRange(word.end, length)) { drawLitLine(line, ink, loose) }
    }
    val lift = LIFT.toPx() * sin(sung.wholeAmount * PI.toFloat()) * (1f - loose)
    translate(top = -lift) {
        clipPath(text.getPathForRange(word.start, word.end)) {
            // Whole: left out, the text keeps the see-through of whatever was drawn with it last.
            drawText(text, brush = line.lightAcross(sung.word, ink, lerp(sung.amount, 1f, loose)), alpha = 1f)
        }
    }
}

private fun Color.dimmed(light: Float) = copy(alpha = alpha * light)

/** A soft edge of light [amount] of the way across [word], in the direction it reads. */
private fun LaidOutLine.lightAcross(word: PlacedWord, ink: Color, amount: Float): Brush {
    val first = text.getBoundingBox(word.start)
    val last = text.getBoundingBox(word.end - 1)
    val isRtl = text.getBidiRunDirection(word.start) == ResolvedTextDirection.Rtl
    val from = if (isRtl) first.right else first.left
    val across = (if (isRtl) last.left else last.right) - from
    val edge = amount * (1f + SOFT_EDGE)
    val lit = from + across * (edge - SOFT_EDGE)
    val unlit = from + across * edge
    val colors = listOf(ink, ink.dimmed(TO_COME))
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
