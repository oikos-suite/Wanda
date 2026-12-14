package com.wander.android.ui.screens.library.soundmap

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.soundmap.SoundMapLayout
import com.wander.android.data.soundmap.SoundMapPoint

/**
 * The map itself: a card with a cross for its axes (calm to energetic upward, slow to fast to the
 * right) and a dot for every song, coloured by its key. The dot nearest the finger swells with a
 * ring; the finger moves from song to song with a tick each time it changes.
 */
@Composable
internal fun SoundMapCanvas(
    points: List<SoundMapPoint>,
    selected: Int,
    gestures: SoundMapGestures,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val colors = remember(points) { points.map(::dotColor) }
    val haptics = LocalHapticFeedback.current
    val last = remember { mutableIntStateOf(-1) }
    val grown by animateFloatAsState(if (selected >= 0) 1f else 0f, label = "dotGrow")
    val description = pluralStringResource(R.plurals.soundmap_description, points.size, points.size)
    Box(
        modifier = modifier
            .clip(MapShape)
            .background(scheme.surfaceContainerLow)
            .semantics { contentDescription = description }
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .soundMapTouch(points, gestures, Inset) { index ->
                    if (index != last.intValue && index >= 0) {
                        last.intValue = index
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }
        ) {
            drawAxes(scheme.outlineVariant)
            val inset = Inset.toPx()
            points.forEachIndexed { i, point ->
                if (i != selected) drawDot(at(point, inset), DotSize.toPx() / 2, colors[i])
            }
            points.getOrNull(selected)?.let { point ->
                val radius = (DotSize + (ChosenSize - DotSize) * grown).toPx() / 2
                drawCircle(scheme.primary.copy(alpha = RING_ALPHA), radius + RingWidth.toPx(), at(point, inset))
                drawDot(at(point, inset), radius, colors[selected])
            }
        }
        AxisLabel(R.string.soundmap_energetic, Alignment.TopCenter)
        AxisLabel(R.string.soundmap_calm, Alignment.BottomCenter)
        AxisLabel(R.string.soundmap_slow, Alignment.CenterStart)
        AxisLabel(R.string.soundmap_fast, Alignment.CenterEnd)
    }
}

@Composable
private fun BoxScope.AxisLabel(@StringRes text: Int, alignment: Alignment) {
    Text(
        text = stringResource(text),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.outline,
        modifier = Modifier
            .align(alignment)
            .padding(12.dp)
            // The card's own colour behind the word, so the axis line stops short of it.
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

private fun DrawScope.drawAxes(color: Color) {
    val edge = AxisInset.toPx()
    drawLine(color, Offset(size.width / 2, edge), Offset(size.width / 2, size.height - edge), 1.dp.toPx())
    drawLine(color, Offset(edge, size.height / 2), Offset(size.width - edge, size.height / 2), 1.dp.toPx())
}

/** A small lit sphere: the colour, and a soft highlight up and to the left. */
private fun DrawScope.drawDot(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius, center)
    val highlight = center - Offset(radius, radius) * HIGHLIGHT_SHIFT
    drawCircle(Color.White.copy(alpha = HIGHLIGHT_ALPHA), radius * HIGHLIGHT_SCALE, highlight)
}

private fun DrawScope.at(point: SoundMapPoint, inset: Float): Offset = Offset(
    inset + point.x * (size.width - 2 * inset),
    inset + (1 - point.y) * (size.height - 2 * inset)
)

internal fun nearestAt(points: List<SoundMapPoint>, at: Offset, size: IntSize, inset: Float): Int {
    val width = (size.width - 2 * inset).coerceAtLeast(1f)
    val height = (size.height - 2 * inset).coerceAtLeast(1f)
    return SoundMapLayout.nearest(points, (at.x - inset) / width, 1 - (at.y - inset) / height, height / width)
}

/** The key's colour, deeper the clearer the key; a song with no clear key is nearly grey. */
private fun dotColor(point: SoundMapPoint): Color =
    Color.hsv(point.hue, MIN_SATURATION + (MAX_SATURATION - MIN_SATURATION) * point.tonal, DOT_VALUE)

private val MapShape = RoundedCornerShape(28.dp)
private val Inset: Dp = 30.dp
private val AxisInset: Dp = 14.dp
private val DotSize: Dp = 12.dp
private val ChosenSize: Dp = 26.dp
private val RingWidth: Dp = 4.dp
private const val RING_ALPHA = 0.45f
private const val HIGHLIGHT_ALPHA = 0.35f
private const val HIGHLIGHT_SCALE = 0.45f
private const val HIGHLIGHT_SHIFT = 0.3f
private const val MIN_SATURATION = 0.12f
private const val MAX_SATURATION = 0.7f
private const val DOT_VALUE = 0.92f
