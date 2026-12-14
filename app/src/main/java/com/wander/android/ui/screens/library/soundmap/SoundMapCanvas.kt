package com.wander.android.ui.screens.library.soundmap

import android.graphics.Bitmap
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.soundmap.SoundMapLayout
import com.wander.android.data.soundmap.SoundMapMist
import com.wander.android.data.soundmap.SoundMapPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The map itself: a card with a cross for its axes (calm to energetic upward, slow to fast to the
 * right) and the songs as a coloured mist ([SoundMapMist]), each tinting its place with its key's
 * colour. The song nearest the finger shows as a lit point with a ring in a soft glow; the finger
 * moves from song to song with a tick each time it changes.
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
    val fogColors = remember(points) { points.map(::fogColor) }
    var area by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    // The last fog stays up while the next one is worked out: the map gains points while the
    // library is being measured, and a fog that went blank for each new song flickered.
    var mist by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(points, area) {
        if (area.width > 0 && area.height > 0) {
            mist = withContext(Dispatchers.Default) { mistImage(points, fogColors, area, density) }
        }
    }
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
                .onSizeChanged { area = it }
                .soundMapTouch(points, gestures, Inset) { index ->
                    if (index != last.intValue && index >= 0) {
                        last.intValue = index
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }
        ) {
            mist?.let { image ->
                drawImage(
                    image = image,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.Low
                )
            }
            drawAxes(scheme.inverseOnSurface.copy(alpha = AXIS_ALPHA))
            points.getOrNull(selected)?.let { point ->
                drawChosen(at(point, Inset.toPx()), colors[selected], scheme.primary, grown)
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
        // Dark on the bright fog, as lettering on a pale card.
        color = MaterialTheme.colorScheme.inverseOnSurface,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .align(alignment)
            .padding(12.dp)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

private fun DrawScope.drawAxes(color: Color) {
    val edge = AxisInset.toPx()
    drawLine(color, Offset(size.width / 2, edge), Offset(size.width / 2, size.height - edge), 1.dp.toPx())
    drawLine(color, Offset(edge, size.height / 2), Offset(size.width - edge, size.height / 2), 1.dp.toPx())
}

/**
 * The song under the finger, out of the mist: a soft white glow that opens as [grown] goes to 1,
 * the ring, and the song's own colour at the centre.
 */
private fun DrawScope.drawChosen(center: Offset, color: Color, ring: Color, grown: Float) {
    val glow = GlowRadius.toPx() * grown
    if (glow > 0f) {
        drawCircle(
            Brush.radialGradient(listOf(Color.White.copy(alpha = GLOW_ALPHA), Color.Transparent), center, glow),
            glow,
            center
        )
    }
    val radius = PointSize.toPx() / 2
    drawCircle(ring.copy(alpha = RING_ALPHA), radius + RingWidth.toPx(), center)
    drawCircle(Color.White, radius, center)
    drawCircle(color, radius * CORE_SHARE, center)
}

/** The mist for [points] at the map's [area] in pixels; see [SoundMapMist]. */
private fun mistImage(points: List<SoundMapPoint>, colors: List<Color>, area: IntSize, density: Density): ImageBitmap {
    val rows = (MIST_COLUMNS * area.height / area.width).coerceAtLeast(1)
    val inset = with(density) { Inset.toPx() }
    val grid = SoundMapMist.Grid(MIST_COLUMNS, rows, inset / area.width, inset / area.height)
    val cell = area.width.toFloat() / MIST_COLUMNS
    val spread = with(density) { Spread.toPx() } / cell
    val pixels = SoundMapMist.pixels(points, IntArray(colors.size) { colors[it].toArgb() }, grid, spread)
    return Bitmap.createBitmap(pixels, MIST_COLUMNS, rows, Bitmap.Config.ARGB_8888).asImageBitmap()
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

/** A song's colour in the fog: its key's hue, stronger than its dot so the blend stays coloured. */
private fun fogColor(point: SoundMapPoint): Color =
    Color.hsv(point.hue, FOG_MIN_SATURATION + (1 - FOG_MIN_SATURATION) * point.tonal * FOG_SATURATION, 1f)

/** The key's colour, deeper the clearer the key; a song with no clear key is nearly grey. */
private fun dotColor(point: SoundMapPoint): Color =
    Color.hsv(point.hue, MIN_SATURATION + (MAX_SATURATION - MIN_SATURATION) * point.tonal, DOT_VALUE)

private val MapShape = RoundedCornerShape(28.dp)
private val Inset: Dp = 30.dp
private val AxisInset: Dp = 14.dp
private val PointSize: Dp = 14.dp
private val RingWidth: Dp = 4.dp
private val GlowRadius: Dp = 56.dp

/** How far each song's colour reaches into the fog (one standard deviation): wide, for broad fields. */
private val Spread: Dp = 42.dp
private const val FOG_MIN_SATURATION = 0.2f
private const val FOG_SATURATION = 0.85f

/** Cells across the mist's grid; the screen smooths it out to the card's size. */
private const val MIST_COLUMNS = 72
private const val RING_ALPHA = 0.55f
private const val GLOW_ALPHA = 0.35f
private const val CORE_SHARE = 0.6f
private const val AXIS_ALPHA = 0.25f
private const val MIN_SATURATION = 0.12f
private const val MAX_SATURATION = 0.7f
private const val DOT_VALUE = 0.92f
