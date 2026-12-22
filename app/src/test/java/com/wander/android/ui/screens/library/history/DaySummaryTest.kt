package com.wander.android.ui.screens.library.history

import com.wander.android.core.database.dao.DayCover
import com.wander.android.data.model.HistoryTrack
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.yearLogOf
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** What a day comes to: its cover, its plays, and the part of it most were in. */
class DaySummaryTest {
    private val track = UnifiedTrack(id = "a", source = SourceType.LOCAL, title = "A", artist = "B")

    private fun playsAt(vararg hours: Int) = hours.mapIndexed { index, hour ->
        val at = LocalDate.of(2026, 12, 12).atTime(LocalTime.of(hour, 30)).toInstant(ZoneOffset.UTC).toEpochMilli()
        HistoryTrack(index.toLong(), at, track)
    }

    private fun part(vararg hours: Int) = mainPart(playsAt(*hours), ZoneOffset.UTC)

    @Test
    fun `a day is named after the part most of it was in`() {
        assertEquals(DayPart.EVENING, part(18, 21, 22, 23, 9))
        assertEquals(DayPart.NIGHT, part(0, 1, 2, 4))
        assertEquals(DayPart.MORNING, part(5, 11))
    }

    @Test
    fun `a day spread out has no main part`() {
        assertNull(part(8, 14, 20))
        assertNull(part())
    }

    @Test
    fun `a day wears the cover it was mostly spent with`() {
        val log = yearLogOf(
            2026,
            listOf(DayCover(346, "one", 3), DayCover(346, "two", 5), DayCover(346, null, 9), DayCover(1, null, 2))
        )
        assertEquals("two", log.days[LocalDate.of(2026, 12, 12)]?.artworkUrl)
        assertEquals(17, log.days[LocalDate.of(2026, 12, 12)]?.plays)
        assertNull(log.days[LocalDate.of(2026, 1, 1)]?.artworkUrl)
        assertEquals(17, log.playsIn(12))
    }

    @Test
    fun `more listening fills more of the square`() {
        assertEquals(0.5f, dayFill(0, 20), 0.001f)
        assertEquals(0.75f, dayFill(10, 20), 0.001f)
        assertEquals(1f, dayFill(90, 20), 0.001f)
    }
}
