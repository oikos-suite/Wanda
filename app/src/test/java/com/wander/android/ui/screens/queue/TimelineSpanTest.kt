package com.wander.android.ui.screens.queue

import com.wander.android.core.playback.SleepTimerState
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimelineSpanTest {
    private fun entry(id: String, durationMs: Long, role: QueueItemRole = QueueItemRole.UP_NEXT) = QueueEntry(
        key = "$id#0#g0",
        track = UnifiedTrack(
            id = id,
            source = SourceType.LOCAL,
            title = id,
            artist = "artist",
            durationMs = durationMs
        ),
        queueIndex = 0,
        role = role
    )

    private val playing = entry("now", 200_000L, QueueItemRole.CURRENT)
    private val next = listOf(entry("a", 180_000L), entry("b", 240_000L))

    @Test
    fun spansRunBackToBackFromWhatIsLeftOfThePlayingTrack() {
        val spans = timelineSpans(playing, 200_000L, positionMs = 50_000L, upcoming = next)!!

        assertEquals(listOf(0L, 150_000L, 330_000L), spans.map { it.startMs })
        assertEquals(570_000L, spans.last().endMs)
    }

    @Test
    fun anUntimedTrackMeansNoTimelineRatherThanAGuess() {
        assertNull(timelineSpans(playing, 200_000L, 0L, next + entry("stream", 0L)))
        assertNull(timelineSpans(playing, currentDurationMs = 0L, positionMs = 0L, upcoming = next))
    }

    @Test
    fun theTimelineRunsAsFarAsTheFirstUntimedTrackAndCountsWhatItLeavesOff() {
        val timed = timedQueue(playing, 200_000L, 0L, next + entry("stream", 0L) + entry("after", 90_000L))!!

        assertEquals(620_000L, timed.spans.last().endMs)
        assertEquals(next.size + 1, timed.spans.size)
        assertEquals(2, timed.untimed)
    }

    @Test
    fun aStopLineSnapsToTheNearestTrackEndAndNeverAboveThePlayingOne() {
        val spans = timelineSpans(playing, 200_000L, 0L, next)!!

        assertEquals(2, keptCount(spans, 370_000L))
        assertEquals(3, keptCount(spans, 600_000L))
        assertEquals(1, keptCount(spans, -40_000L))
    }

    @Test
    fun onlyAnAfterTrackTimerDrawsTheLineAboveTheEnd() {
        val spans = timelineSpans(playing, 200_000L, 0L, next)!!

        assertEquals(2, keptBy(spans, SleepTimerState.AfterTrack("a", "a")))
        assertEquals(3, keptBy(spans, SleepTimerState.Countdown(endsAtElapsedMs = 1L)))
        assertEquals(3, keptBy(spans, SleepTimerState.AfterTrack("gone", "gone")))
    }

    @Test
    fun clockMarksLandOnRoundLocalTimes() {
        // 20:41:00 UTC, in a zone one hour ahead: 21:41 local. Next marks: 21:50, 22:00, 22:10.
        val now = (20 * 3_600_000L) + (41 * 60_000L)
        val ticks = clockTicks(now, zoneOffsetMs = 3_600_000L, totalMs = 30 * 60_000L, stepMs = 600_000L)

        assertEquals(listOf(9 * 60_000L, 19 * 60_000L, 29 * 60_000L), ticks)
    }

    @Test
    fun longerQueuesGetSparserMarks() {
        assertEquals(600_000L, tickStepMs(90 * 60_000L))
        assertEquals(1_800_000L, tickStepMs(4 * 3_600_000L))
        assertEquals(3_600_000L, tickStepMs(9 * 3_600_000L))
    }
}
