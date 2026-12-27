package com.wander.android.ui.screens.player.lyrics

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.data.model.LyricLine
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.screens.player.face.PlayerFaces
import kotlin.math.abs
import kotlin.math.min

/**
 * The timed lines, the one being sung in the upper middle and the rest falling back from it. Drag
 * them to look for a moment, tap one to go there.
 *
 * Each line is measured once and then only moved, dimmed and blurred by its layer, so a line change
 * costs no layout; only the line being sung is drawn again as the light crosses it.
 */
@Composable
internal fun LyricLines(
    lines: List<LyricLine>,
    roll: LyricsRoll,
    faces: PlayerFaces,
    /** The line being sung, or -1 before the first. */
    sung: State<Int>,
    /** The moment the voice is at, in the lyrics' own time. */
    lyricTimeMs: () -> Long,
    /** False to light a whole line at once, the moment it is sung. */
    wordByWord: Boolean,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val sheet = rememberSheet(lines)
        val middle = constraints.maxHeight * SUNG_LINE_AT
        val loose = roll.loosened()
        val haptics = rememberHaptics()
        LaunchedEffect(roll.line) { if (roll.isDragged) haptics.tick() }
        val around by remember(roll) { derivedStateOf { roll.line } }

        Canvas(
            Modifier
                .fillMaxSize()
                .draggable(
                    state = rememberDraggableState { roll.dragBy(sheet, -it) },
                    orientation = Orientation.Vertical,
                    enabled = faces.isUp,
                    onDragStarted = { roll.grab() },
                    onDragStopped = { velocity -> roll.release(sheet, -velocity) }
                )
                .pointerInput(sheet, roll, middle) {
                    detectTapGestures { touch ->
                        sheet.lineAt(touch.y - middle, roll.at)?.let { roll.land(sheet, it) }
                    }
                }
        ) {}
        val reach = LyricSheet.REACH.toInt()
        for (index in (around - reach).coerceAtLeast(0)..(around + reach).coerceAtMost(lines.lastIndex)) {
            key(index) {
                val line = sheet.line(index)
                Canvas(
                    Modifier
                        .graphicsLayer { stand(sheet, index, roll.at, middle, faces.lyrics, loose.value) }
                        .size(line.width(), line.height())
                        .semantics {
                            text = line.text.layoutInput.text
                            onClick { roll.land(sheet, index); true }
                        }
                ) {
                    when {
                        // Its light goes with it as it rolls away: only the line being sung is lit.
                        index < sung.value ->
                            drawLitLine(line, maxOf(loose.value, 1f - (roll.at - index).coerceIn(0f, 1f)))
                        index > sung.value -> drawLitLine(line, loose.value)
                        wordByWord -> drawSungLine(line, line.sungAt(lyricTimeMs()), loose.value)
                        else -> drawLitLine(line, 1f)
                    }
                }
            }
        }
        PickedMoment(roll, lines, loose, Modifier.graphicsLayer { translationY = middle - size.height / 2f })
    }
}

@Composable
private fun BoxWithConstraintsScope.rememberSheet(lines: List<LyricLine>): LyricSheet {
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val style = lyricStyle()
    val rest = stringResource(R.string.lyrics_rest)
    val density = LocalDensity.current
    val width = constraints.maxWidth
    return remember(lines, measurer, style, rest, density, width) {
        with(density) {
            LyricSheet(lines, measurer, style, width - (LineInset * 2).roundToPx(), LineGap.toPx(), rest)
        }
    }
}

@Composable
private fun LaidOutLine.width() = with(LocalDensity.current) { text.size.width.toDp() }

@Composable
private fun LaidOutLine.height() = with(LocalDensity.current) { text.size.height.toDp() }

/** Puts line [index] in its place around the middle, further back the further it is from it. */
private fun GraphicsLayerScope.stand(
    sheet: LyricSheet,
    index: Int,
    at: Float,
    middle: Float,
    open: Float,
    loose: Float
) {
    val away = abs(index - at)
    val closed = 1f - open.coerceAtMost(1f)
    val rise = (RISE + RISE_EACH * (index - at).coerceAtLeast(0f)) * closed
    transformOrigin = LineStart
    translationX = LineInset.toPx()
    translationY = middle + sheet.offset(index, at) - sheet.line(index).height / 2f + rise.toPx()
    val scale = 1f - min(away, 1f) * SMALLER
    scaleX = scale
    scaleY = scale
    val arrived = (open * ARRIVES_FAST - ARRIVES_LATE - away * ARRIVES_IN_TURN).coerceIn(0f, 1f)
    alpha = arrived * (1f - min(away, FAINTEST_AT) * lerp(FAINTER, FAINTER_LOOSE, loose))
    val blur = min(away, BLURREST_AT) * BlurEach.toPx() * (1f - loose)
    // Older Android can't blur a layer; there, the lines only fade.
    renderEffect = if (blur > LEAST_BLUR && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        BlurEffect(blur, blur, TileMode.Decal)
    } else {
        null
    }
}

/** A line grows and shrinks from its first letter. */
private val LineStart = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0.5f)

/** Where the line being sung stands, down the page. */
private const val SUNG_LINE_AT = 0.42f
private val LineInset = 24.dp
private val LineGap = 18.dp
private const val SMALLER = 0.07f
private const val FAINTER = 0.16f
private const val FAINTER_LOOSE = 0.08f
private const val FAINTEST_AT = 4f
private const val BLURREST_AT = 3.5f
private const val LEAST_BLUR = 0.3f
private val BlurEach = 1.1.dp

/** Lines come up from below as the lyrics show, the furthest last. */
private val RISE = 90.dp
private val RISE_EACH = 40.dp
private const val ARRIVES_FAST = 1.8f
private const val ARRIVES_LATE = 0.6f
private const val ARRIVES_IN_TURN = 0.04f
