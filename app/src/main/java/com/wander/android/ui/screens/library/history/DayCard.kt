package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.wander.android.data.model.YearLog
import com.wander.android.ui.components.Artwork
import kotlin.math.roundToInt

/**
 * A day growing out of its square into a whole page: the square's cover becomes the page's head,
 * the same picture all the way, and [page] comes up under it. The page is laid out once at its full
 * size, so growing only moves and clips it.
 */
@Composable
internal fun DayCard(
    state: HistoryZoom,
    geometry: CalendarGeometry,
    log: YearLog?,
    scrolled: () -> Float,
    modifier: Modifier = Modifier,
    page: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val day = log?.days?.get(state.day)
    val fill = if (day == null || log == null) 1f else dayFill(day.plays, log.fullDay)
    val rect = geometry.dayRect(state.day).let { it.deflate(it.width * (1f - fill) / 2) }
    val fade = Brush.verticalGradient(
        0f to scheme.background.copy(alpha = 0.2f),
        0.4f to scheme.background.copy(alpha = 0f),
        1f to scheme.background
    )
    Layout(
        contents = listOf(
            {
                Artwork(
                    url = day?.artworkUrl,
                    contentDescription = null,
                    sizeDp = geometry.width.dp,
                    shape = RoundedCornerShape(0.dp),
                    crossfade = true,
                    modifier = Modifier.drawWithContent {
                        drawContent()
                        drawRect(fade, alpha = (state.open.value * 2f - 0.5f).coerceIn(0f, 1f))
                    }
                )
            },
            page
        ),
        modifier = modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                val open = state.open.value.coerceAtMost(1f)
                val grown = open.coerceAtLeast(0f)
                val width = lerp(rect.width.dp.toPx(), constraints.maxWidth.toFloat(), open).roundToInt()
                val height = lerp(rect.height.dp.toPx(), constraints.maxHeight.toFloat(), open).roundToInt()
                val size = Constraints.fixed(width.coerceAtLeast(0), height.coerceAtLeast(0))
                val placeable = measurable.measure(size)
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.placeWithLayer(0, 0) {
                        translationX = lerp(rect.left.dp.toPx(), 0f, open)
                        translationY = lerp(rect.top.dp.toPx(), 0f, open)
                        val round = lerp(rect.width * SQUARE_ROUND, PAGE_ROUND, (grown * 2f).coerceAtMost(1f))
                        shape = RoundedCornerShape((round * (1f - grown * grown * grown * grown)).dp)
                        clip = true
                    }
                }
            }
            .background(scheme.background)
    ) { (pictures, pages), constraints ->
        val open = state.open.value.coerceIn(0f, 1f)
        // The whole page shrinks with the card, so nothing on it is cut off on its way.
        val scale = constraints.maxWidth / geometry.width.dp.toPx()
        val hero = lerp(constraints.maxWidth.toFloat(), HeroHeight.toPx() * scale, open).roundToInt()
        val picture = pictures.map { it.measure(Constraints.fixed(constraints.maxWidth, hero)) }
        val full = Constraints.fixed(geometry.width.dp.roundToPx(), geometry.pageHeight.dp.roundToPx())
        val body = pages.map { it.measure(full) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            picture.forEach { it.placeWithLayer(0, 0) { translationY = -scrolled() * PARALLAX } }
            body.forEach {
                it.placeWithLayer(0, 0) {
                    transformOrigin = TransformOrigin(0f, 0f)
                    scaleX = scale
                    scaleY = scale
                    alpha = (open * 2.4f - 1.1f).coerceIn(0f, 1f)
                    translationY = (1f - open) * PageRise.toPx()
                }
            }
        }
    }
}

internal val HeroHeight = 320.dp
private val PageRise = 50.dp
private const val SQUARE_ROUND = 0.3f
private const val PAGE_ROUND = 28f
private const val PARALLAX = 0.5f
