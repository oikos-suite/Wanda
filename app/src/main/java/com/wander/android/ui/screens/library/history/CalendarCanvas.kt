package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.DayLog
import com.wander.android.data.model.YearLog
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle as NameStyle
import java.util.Locale

/**
 * The calendar itself, drawn whole at every zoom: each day a square in its cover's colour, fuller
 * the more was played, that turns into the cover as its month comes near. One drawing, so zooming
 * moves nothing but the drawing's own scale, and there is nothing to swap half way.
 */
@Composable
internal fun CalendarCanvas(
    state: HistoryZoom,
    geometry: CalendarGeometry,
    years: Map<Int, YearLog>,
    tiles: Map<String, CoverTile>,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ink = CalendarInk(
        empty = scheme.onSurface.copy(alpha = 0.07f),
        waiting = scheme.primary.copy(alpha = 0.45f),
        label = scheme.onSurfaceVariant
    )
    val measurer = rememberTextMeasurer()
    val type = MaterialTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    val labels =
        remember(measurer, type, locale) { CalendarLabels(measurer, type.labelMedium, type.labelMedium, locale) }

    Canvas(modifier.fillMaxSize()) {
        val zoom = state.zoom.value
        val at = state.month.value
        val year = state.year.value
        val plane = geometry.plane(zoom, at)
        for ((number, log) in years) {
            val first = CalendarGeometry.index(YearMonth.of(number, 1))
            for (index in first until first + CalendarGeometry.MONTHS) {
                val place = geometry.block(index, plane, zoom, at, year)
                val x = plane.x + place.x * plane.scale
                val isOff = x > geometry.width || x + geometry.blockWidth * plane.scale < 0f
                if (place.alpha <= 0.01f || isOff) continue
                val near = if (place.isNear) (zoom * 2f - 1f).coerceIn(0f, 1f) else 0f
                translate(x.dp.toPx(), (plane.y + place.y * plane.scale).dp.toPx()) {
                    val month = CalendarGeometry.month(index)
                    drawMonth(month, log, geometry, plane.scale, tiles, labels, ink, place.alpha, near)
                }
            }
        }
    }
}

private fun DrawScope.drawMonth(
    month: YearMonth,
    log: YearLog,
    geometry: CalendarGeometry,
    scale: Float,
    tiles: Map<String, CoverTile>,
    labels: CalendarLabels,
    ink: CalendarInk,
    alpha: Float,
    near: Float
) {
    val named = alpha * (1f - (scale - 1f) * LABEL_GOES).coerceIn(0f, 1f)
    if (named > 0.01f) {
        scale(scale, pivot = Offset.Zero) {
            drawText(labels.months[month.monthValue - 1], color = ink.label, alpha = named)
        }
    }
    val cell = (geometry.cell * scale).dp.toPx()
    for (day in 1..month.lengthOfMonth()) {
        val left = (geometry.dayX(month, day) * scale).dp.toPx()
        val top = (geometry.dayY(month, day) * scale).dp.toPx()
        translate(left, top) {
            val played = log.days[month.atDay(day)]
            drawDay(cell, played, log.fullDay, tiles, ink, alpha, near)
            if (near > 0.01f) {
                // On the day's cover, however small it is, so that white always has a picture under it.
                val inset = if (played == null) 0f else cell * (1f - dayFill(played.plays, log.fullDay)) / 2
                drawText(
                    textLayoutResult = labels.days[day - 1],
                    color = if (played == null) ink.label else Color.White,
                    topLeft = Offset(inset + NumberInset.toPx(), inset + NumberInset.toPx() / 2),
                    alpha = near * alpha,
                    // Said outright: left out, a number keeps the shadow another month drew it with.
                    shadow = if (played == null) Shadow.None else Shadow(NumberShade, blurRadius = 4.dp.toPx())
                )
            }
        }
    }
}

private fun DrawScope.drawDay(
    cell: Float,
    day: DayLog?,
    fullDay: Int,
    tiles: Map<String, CoverTile>,
    ink: CalendarInk,
    alpha: Float,
    near: Float
) {
    drawRoundRect(ink.empty, size = Size(cell, cell), cornerRadius = CornerRadius(cell * ROUND), alpha = alpha)
    if (day == null) return
    val side = cell * dayFill(day.plays, fullDay)
    val tile = day.artworkUrl?.let(tiles::get)
    translate((cell - side) / 2, (cell - side) / 2) {
        val picture = (near * 1.6f).coerceIn(0f, 1f)
        if (tile == null || picture < 1f) {
            drawRoundRect(
                color = tile?.tint ?: ink.waiting,
                size = Size(side, side),
                cornerRadius = CornerRadius(side * ROUND),
                alpha = alpha
            )
        }
        if (tile != null && picture > 0f) {
            scale(side / tile.size, pivot = Offset.Zero) {
                drawRoundRect(
                    brush = tile.brush,
                    size = Size(tile.size.toFloat(), tile.size.toFloat()),
                    cornerRadius = CornerRadius(tile.size * ROUND),
                    alpha = alpha * picture
                )
            }
        }
    }
}

@Immutable
private class CalendarInk(val empty: Color, val waiting: Color, val label: Color)

/** The words on the calendar, laid out once: twelve names and thirty-one numbers. */
private class CalendarLabels(
    measurer: TextMeasurer,
    name: TextStyle,
    number: TextStyle,
    locale: Locale
) {
    val months: List<TextLayoutResult> = Month.entries.map {
        measurer.measure(monthName(it, locale), name.copy(fontWeight = FontWeight.SemiBold))
    }
    val days: List<TextLayoutResult> = (1..LONGEST_MONTH).map {
        measurer.measure(it.toString(), number.copy(fontWeight = FontWeight.Bold))
    }
}

/** "December", as a title: some languages write their months small. */
internal fun monthName(month: Month, locale: Locale): String =
    month.getDisplayName(NameStyle.FULL_STANDALONE, locale).replaceFirstChar { it.titlecase(locale) }

private const val ROUND = 0.3f
private val NumberShade = Color.Black.copy(alpha = 0.7f)
private const val LONGEST_MONTH = 31

/** The small months' names are gone a third of the way in. */
private const val LABEL_GOES = 1.2f
private val NumberInset = 5.dp
