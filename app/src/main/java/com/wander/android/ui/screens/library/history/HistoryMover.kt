package com.wander.android.ui.screens.library.history

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.wander.android.ui.components.PulledPage
import com.wander.android.ui.screens.library.history.CalendarGeometry.Companion.MONTHS
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Moves [state] about: every tap, pinch, swipe and pull in History ends in one of these. */
@Stable
internal class HistoryMover(
    private val state: HistoryZoom,
    private val scope: CoroutineScope,
    private val zooming: AnimationSpec<Float>,
    private val turning: AnimationSpec<Float>
) : PulledPage {
    /** The first and last month there is anything to see in. */
    var months: IntRange = state.month.value.roundToInt().let { it..it }

    /** The years [months] reach over, as [CalendarGeometry] counts them. */
    val years: IntRange get() = months.first.floorDiv(MONTHS)..months.last.floorDiv(MONTHS)

    override val isUp: Boolean get() = state.level == HistoryLevel.DAY

    /** History's opening: the year is seen for a moment, then its month comes up to meet you. */
    fun enter() {
        scope.launch {
            delay(ENTER_AFTER_MS)
            if (state.level == HistoryLevel.YEAR) goTo(HistoryLevel.MONTH)
        }
    }

    fun goTo(level: HistoryLevel, velocity: Float = 0f) {
        if (level == HistoryLevel.YEAR) scope.launch { state.year.snapTo(yearOf(state.month.targetValue)) }
        if (level == HistoryLevel.DAY) state.isDayShown = true
        state.level = level
        scope.launch { state.zoom.animateTo(if (level == HistoryLevel.YEAR) 0f else 1f, zooming) }
        scope.launch {
            state.open.animateTo(if (level == HistoryLevel.DAY) 1f else 0f, zooming, velocity)
            if (level != HistoryLevel.DAY) state.isDayShown = false
        }
    }

    fun showMonth(index: Int) {
        aimAt(index)
        goTo(HistoryLevel.MONTH)
    }

    fun showDay(day: LocalDate) {
        pick(day)
        goTo(HistoryLevel.DAY)
    }

    /** Makes [day] the one to zoom to, without going there yet. */
    fun pick(day: LocalDate) {
        state.day = day
        aimAt(CalendarGeometry.index(YearMonth.from(day)))
    }

    /** Makes the month at [index] the one a zoom goes to. */
    fun aimAt(index: Int) {
        scope.launch { state.month.snapTo(index.toFloat()) }
    }

    /** Goes on by whole pages: years with the year in view, else months. */
    fun step(pages: Int) = settle((page().targetValue.roundToInt() + pages).toFloat(), velocity = 0f)

    /** The page a swipe starting now would turn from. */
    fun page() = if (state.level == HistoryLevel.YEAR) state.year else state.month

    fun followPage(at: Float) {
        val pages = pages()
        scope.launch { page().snapTo(at.coerceIn(pages.first - PAGE_GIVE, pages.last + PAGE_GIVE)) }
    }

    /** Settles on the page nearest [at], carrying on at the [velocity] the finger left at. */
    fun settle(at: Float, velocity: Float) {
        val to = at.roundToInt().coerceIn(pages())
        scope.launch {
            page().animateTo(to.toFloat(), turning, velocity)
            // The same month of the year now in view is the one to zoom to.
            if (state.level == HistoryLevel.YEAR) {
                val month = to * MONTHS + state.month.value.roundToInt().mod(MONTHS)
                state.month.snapTo(month.coerceIn(months).toFloat())
            }
        }
    }

    private fun pages(): IntRange =
        if (state.level == HistoryLevel.YEAR) years else months

    /** Follows a pinch, from 0 with the year in view to 2 with a day. */
    fun pinchTo(depth: Float) {
        if (depth > 1f) state.isDayShown = true
        scope.launch { state.zoom.snapTo(depth.coerceIn(0f, 1f)) }
        scope.launch { state.open.snapTo((depth - 1f).coerceIn(0f, 1f)) }
    }

    override fun pullTo(open: Float) {
        scope.launch { state.open.snapTo(open) }
    }

    override fun reopen() = goTo(HistoryLevel.DAY)

    override fun close(velocity: Float) {
        if (isUp) goTo(HistoryLevel.MONTH, velocity)
    }

    private fun yearOf(month: Float) = month.roundToInt().floorDiv(MONTHS).toFloat()
}

@Composable
internal fun rememberHistoryMover(state: HistoryZoom): HistoryMover {
    val scope = rememberCoroutineScope()
    val zooming = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    val turning = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    return remember(state, scope, zooming, turning) { HistoryMover(state, scope, zooming, turning) }
}

/** How far past the first and last page a finger can drag. */
private const val PAGE_GIVE = 0.2f
private const val ENTER_AFTER_MS = 350L
