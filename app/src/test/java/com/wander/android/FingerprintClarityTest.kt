package com.wander.android

import com.wander.android.core.audio.fingerprint.AnalysisBlocker
import com.wander.android.core.audio.fingerprint.AnalysisFailure
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.repository.FingerprintStatus
import com.wander.android.ui.screens.settings.FingerprintActivity
import com.wander.android.ui.screens.settings.FingerprintRow
import com.wander.android.ui.screens.settings.failuresOf
import com.wander.android.ui.screens.settings.sectionsOf
import org.junit.Assert.assertEquals
import org.junit.Test

class FingerprintClarityTest {

    private fun row(id: String, source: SourceType, status: FingerprintStatus, failure: AnalysisFailure? = null) =
        FingerprintRow(UnifiedTrack(id = id, source = source, title = id, artist = "a"), status, failure)

    private fun activity(
        paused: Boolean = false,
        modelReady: Boolean = true,
        measuring: Boolean = false,
        remaining: Int = 0,
        failed: Int = 0,
        blocker: AnalysisBlocker? = null
    ) = FingerprintActivity.of(paused, modelReady, measuring, remaining, failed, blocker)

    @Test
    fun `every source gets a group, so the groups add up to the total`() {
        val rows = listOf(
            row("1", SourceType.DEEZER, FingerprintStatus.MISSING),
            row("2", SourceType.NAVIDROME, FingerprintStatus.INDEXED),
            row("3", SourceType.PODCAST, FingerprintStatus.MISSING),
            row("4", SourceType.LOCAL, FingerprintStatus.INDEXED)
        )
        val sections = sectionsOf(rows)
        assertEquals(
            listOf(SourceType.NAVIDROME, SourceType.LOCAL, SourceType.DEEZER, SourceType.PODCAST),
            sections.map { it.source }
        )
        assertEquals(rows.size, sections.sumOf { it.rows.size })
    }

    @Test
    fun `failures are counted by reason in a fixed order`() {
        val rows = listOf(
            row("1", SourceType.NAVIDROME, FingerprintStatus.MISSING, AnalysisFailure.ERROR),
            row("2", SourceType.NAVIDROME, FingerprintStatus.MISSING, AnalysisFailure.UNREACHABLE),
            row("3", SourceType.NAVIDROME, FingerprintStatus.MISSING, AnalysisFailure.UNREACHABLE),
            row("4", SourceType.NAVIDROME, FingerprintStatus.MISSING)
        )
        val failures = failuresOf(rows)
        assertEquals(listOf(AnalysisFailure.UNREACHABLE, AnalysisFailure.ERROR), failures.keys.toList())
        assertEquals(2, failures[AnalysisFailure.UNREACHABLE])
    }

    @Test
    fun `a stored reason from another build reads as an unexpected error`() {
        assertEquals(AnalysisFailure.UNREADABLE, AnalysisFailure.fromStored("UNREADABLE"))
        assertEquals(AnalysisFailure.ERROR, AnalysisFailure.fromStored("SOMETHING_OLD"))
        assertEquals(AnalysisFailure.ERROR, AnalysisFailure.fromStored(null))
    }

    @Test
    fun `pause and a missing model come before anything else`() {
        assertEquals(FingerprintActivity.PAUSED, activity(paused = true, measuring = true, remaining = 5))
        assertEquals(FingerprintActivity.NO_MODEL, activity(modelReady = false, remaining = 5))
    }

    @Test
    fun `songs left say what they wait on`() {
        assertEquals(
            FingerprintActivity.MEASURING,
            activity(measuring = true, remaining = 5, blocker = AnalysisBlocker.NETWORK)
        )
        assertEquals(FingerprintActivity.WAITING_NETWORK, activity(remaining = 5, blocker = AnalysisBlocker.NETWORK))
        assertEquals(FingerprintActivity.WAITING_BATTERY, activity(remaining = 5, blocker = AnalysisBlocker.BATTERY))
        assertEquals(FingerprintActivity.STARTING, activity(remaining = 5))
    }

    @Test
    fun `nothing left is done, or done but for the failures`() {
        assertEquals(FingerprintActivity.RETRY_LATER, activity(failed = 2, blocker = AnalysisBlocker.NETWORK))
        assertEquals(FingerprintActivity.DONE, activity(blocker = AnalysisBlocker.BATTERY))
    }
}
