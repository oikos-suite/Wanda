package com.wander.android.ui.screens.library.history

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.util.lerp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Where every month and day of the calendar is, from the year as twelve small months to one month
 * filling the width. All in dp and from numbers alone, so it can be tested without a screen.
 *
 * Months are counted on from January [YEAR_ZERO] ([index]), and years with them, so that December and
 * the January after it are neighbours like any two months. Counting from a year close by keeps a
 * fraction of a month exact enough to follow a finger.
 */
@Immutable
internal class CalendarGeometry(
    val width: Float,
    val pageHeight: Float,
    /** Where the page's bar ends and the calendar's own title starts. */
    val top: Float,
    /** What the dock and the mini player cover at the foot. */
    bottom: Float,
    private val firstDay: DayOfWeek
) {
    val yearTop: Float = top + YEAR_TITLE
    val foot: Float = pageHeight - bottom

    /** One dp of the drawing, on a screen where the whole year fits as drawn. */
    private val unit = minOf(width / DRAWN_WIDTH, (foot - yearTop) / DRAWN_HEIGHT).coerceAtLeast(MIN_UNIT)
    private val yearLeft = (width - DRAWN_WIDTH * unit) / 2

    val monthTop: Float = top + MONTH_TITLE
    private val monthPitch = minOf((width - SIDE * 2) / (WEEK - GAP_SHARE), (foot - monthTop) / WEEKS)
        .coerceAtLeast(PITCH * unit)
    private val monthLeft = (width - monthPitch * (WEEK - GAP_SHARE)) / 2

    /** How much larger a month is on its own than in its year. */
    val zoomScale: Float = monthPitch / (PITCH * unit)

    /** A day's square, in its year and in its month. */
    val cell: Float = PITCH * unit * (1f - GAP_SHARE)
    val monthCell: Float = cell * zoomScale
    val monthPitchWidth: Float get() = monthPitch
    val weekdaysLeft: Float get() = monthLeft
    val labelHeight: Float = LABEL * unit

    /** Where [month]'s block starts in its own year's page. */
    fun blockX(month: Int): Float = yearLeft + (BLOCK_LEFT + month.mod(MONTHS) % COLUMNS * COLUMN) * unit
    fun blockY(month: Int): Float = yearTop + month.mod(MONTHS) / COLUMNS * ROW * unit
    val blockWidth: Float = PITCH * WEEK * unit
    val blockHeight: Float = (ROW - LABEL) * unit

    /** How many squares stand empty before the 1st. */
    fun offset(month: YearMonth): Int = (month.atDay(1).dayOfWeek.value - firstDay.value).mod(WEEK)

    fun rows(month: YearMonth): Int = ceil((offset(month) + month.lengthOfMonth()) / WEEK.toFloat()).toInt()

    /** Where a day's square starts inside its month's block, at the year's size. */
    fun dayX(month: YearMonth, day: Int): Float = (offset(month) + day - 1).mod(WEEK) * PITCH * unit
    fun dayY(month: YearMonth, day: Int): Float = (LABEL_ROOM + (offset(month) + day - 1) / WEEK * PITCH) * unit

    /**
     * The whole calendar's own zoom and shift: [zoom] 0 is the year, 1 the month at [at], which may
     * lie between two while a finger swipes from one to the next.
     */
    fun plane(zoom: Float, at: Float): CalendarPlane {
        val near = floor(at).toInt()
        val way = at - near
        val x = lerp(blockX(near), blockX(near + 1), way)
        val y = lerp(blockY(near), blockY(near + 1), way)
        return CalendarPlane(
            scale = lerp(1f, zoomScale, zoom),
            x = lerp(0f, monthLeft - x * zoomScale, zoom),
            y = lerp(0f, monthTop - (LABEL_ROOM * unit + y) * zoomScale, zoom),
            focusX = x,
            focusY = y
        )
    }

    /**
     * Where [month]'s block is on [plane], in the plane's own dp: its place in the year, or, being
     * the month in view or next to it, on its way to a page of its own beside it.
     */
    fun block(month: Int, plane: CalendarPlane, zoom: Float, at: Float, year: Float): BlockPlace {
        val away = month - at
        val page = (month.floorDiv(MONTHS) - year) * width
        val x = blockX(month) + page
        val y = blockY(month)
        val near = abs(away) < 1f + NEAR_SLACK
        if (!near) return BlockPlace(x, y, alpha = 1f - (zoom * 2.2f).coerceIn(0f, 1f), isNear = false)
        val zoomed = zoom.coerceIn(0f, 1f)
        return BlockPlace(
            x = lerp(x, plane.focusX + away * width / zoomScale, zoomed),
            y = lerp(y, plane.focusY, zoomed),
            alpha = 1f,
            isNear = true
        )
    }

    /** A day's square on the screen with its month filling the width. */
    fun dayRect(date: LocalDate): Rect {
        val month = YearMonth.from(date)
        val left = monthLeft + dayX(month, date.dayOfMonth) * zoomScale
        val top = monthTop + (dayY(month, date.dayOfMonth) - LABEL_ROOM * unit) * zoomScale
        return Rect(left, top, left + monthCell, top + monthCell)
    }

    /** Where what follows a month's weeks starts. */
    fun monthFoot(month: YearMonth): Float = monthTop + rows(month) * monthPitch

    /** The month whose block is at ([x], [y]) with the whole year in view. */
    fun monthAt(x: Float, y: Float): Int? = (0 until MONTHS).firstOrNull { month ->
        val left = blockX(month) - BLOCK_SLACK
        val top = blockY(month) - BLOCK_SLACK
        x in left..left + blockWidth + BLOCK_SLACK * 2 && y in top..top + blockHeight + BLOCK_SLACK * 2
    }

    companion object {
        const val MONTHS = 12
        const val WEEK = 7
        private const val WEEKS = 6
        private const val COLUMNS = 3
        private const val SIDE = 20f

        // The year as drawn, 390 dp wide: three months across, four down.
        private const val DRAWN_WIDTH = 390f
        private const val DRAWN_HEIGHT = 592f
        private const val BLOCK_LEFT = 24f
        private const val COLUMN = 122f
        private const val ROW = 150f
        private const val PITCH = 14f
        private const val LABEL = 14f
        private const val LABEL_ROOM = 18f

        /** The share of a day's place that is the gap after it. */
        private const val GAP_SHARE = 1f / 7f
        private const val MIN_UNIT = 0.4f
        private const val YEAR_TITLE = 68f
        private const val MONTH_TITLE = 92f
        private const val NEAR_SLACK = 0.05f
        private const val BLOCK_SLACK = 6f

        private const val YEAR_ZERO = 2000

        fun index(month: YearMonth): Int = yearIndex(month.year) * MONTHS + month.monthValue - 1
        fun month(index: Int): YearMonth = YearMonth.of(yearAt(index.floorDiv(MONTHS)), index.mod(MONTHS) + 1)
        fun yearIndex(year: Int): Int = year - YEAR_ZERO
        fun yearAt(index: Int): Int = index + YEAR_ZERO
    }
}

/** The calendar's zoom ([scale]) and shift, and the point of the year the zoom goes to. */
@Immutable
internal class CalendarPlane(val scale: Float, val x: Float, val y: Float, val focusX: Float, val focusY: Float)

/** See [CalendarGeometry.block]. */
@Immutable
internal data class BlockPlace(val x: Float, val y: Float, val alpha: Float, val isNear: Boolean)

/** How much of its square a day fills: more with more listening, never too little to see. */
internal fun dayFill(plays: Int, fullDay: Int): Float =
    lerp(LEAST_FILL, 1f, (plays / fullDay.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f))

private const val LEAST_FILL = 0.5f
