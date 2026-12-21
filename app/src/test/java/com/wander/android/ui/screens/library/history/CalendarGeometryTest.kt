package com.wander.android.ui.screens.library.history

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where months and days are, on a phone 411 × 914 dp with the dock and the mini player over its foot. */
class CalendarGeometryTest {
    private val geometry = CalendarGeometry(411f, 914f, top = 112f, bottom = 150f, firstDay = DayOfWeek.MONDAY)
    private val december = YearMonth.of(2026, 12)

    @Test
    fun `months count on across years`() {
        val index = CalendarGeometry.index(december)
        assertEquals(YearMonth.of(2027, 1), CalendarGeometry.month(index + 1))
        assertEquals(YearMonth.of(1999, 12), CalendarGeometry.month(CalendarGeometry.index(YearMonth.of(2000, 1)) - 1))
        assertEquals(YearMonth.of(1987, 5), CalendarGeometry.month(CalendarGeometry.index(YearMonth.of(1987, 5))))
    }

    @Test
    fun `weeks start on the phone's first day`() {
        // The 1st of December 2026 is a Tuesday.
        assertEquals(1, geometry.offset(december))
        val sunday = CalendarGeometry(411f, 914f, top = 112f, bottom = 150f, firstDay = DayOfWeek.SUNDAY)
        assertEquals(2, sunday.offset(december))
    }

    @Test
    fun `the whole year fits over the dock`() {
        for (height in listOf(700f, 800f, 914f)) {
            val page = CalendarGeometry(411f, height, top = 112f, bottom = 150f, firstDay = DayOfWeek.MONDAY)
            assertTrue(page.blockY(11) + page.blockHeight <= page.foot + 1f)
            assertTrue(page.blockX(2) + page.blockWidth <= 411f)
        }
    }

    /** Zoomed all the way in, the month in the year's drawing lands exactly where its days can be touched. */
    @Test
    fun `a day is drawn where it is touched`() {
        val at = CalendarGeometry.index(december)
        val plane = geometry.plane(zoom = 1f, at = at.toFloat())
        val year = CalendarGeometry.yearIndex(2026).toFloat()
        val block = geometry.block(at, plane, zoom = 1f, at = at.toFloat(), year = year)
        val drawn = plane.x + (block.x + geometry.dayX(december, 12)) * plane.scale
        val rect = geometry.dayRect(LocalDate.of(2026, 12, 12))
        assertEquals(rect.left, drawn, 0.5f)
        assertEquals(rect.top, plane.y + (block.y + geometry.dayY(december, 12)) * plane.scale, 0.5f)
        assertTrue(rect.right <= 411f)
    }

    @Test
    fun `a month's neighbours wait one page to each side`() {
        val at = CalendarGeometry.index(december)
        val plane = geometry.plane(zoom = 1f, at = at.toFloat())
        val year = CalendarGeometry.yearIndex(2026).toFloat()
        fun left(month: Int) = plane.x + geometry.block(month, plane, 1f, at.toFloat(), year).x * plane.scale
        assertEquals(411f, left(at + 1) - left(at), 0.5f)
        assertEquals(-411f, left(at - 1) - left(at), 0.5f)
    }

    @Test
    fun `a finger finds the month under it`() {
        assertEquals(11, geometry.monthAt(geometry.blockX(11) + 40f, geometry.blockY(11) + 60f))
        assertNull(geometry.monthAt(5f, 5f))
    }
}
