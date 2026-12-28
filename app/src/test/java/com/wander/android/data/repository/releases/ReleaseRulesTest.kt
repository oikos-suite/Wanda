package com.wander.android.data.repository.releases

import com.wander.android.data.model.ReleaseKind
import com.wander.android.data.repository.releases.ReleaseRules.RecordKey
import com.wander.android.data.sources.deezer.DeezerRecord
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseRulesTest {
    private val today = LocalDate.of(2026, 12, 28)
    private val since = today.minusDays(30)

    @Test
    fun `only what came out inside the window is a candidate`() {
        assertEquals(
            listOf("today", "edge"),
            candidates(
                record("today", "Out today", on = today),
                record("edge", "A month ago", on = since),
                record("late", "Just past it", on = since.minusDays(1)),
                record("old", "Discovery", on = LocalDate.of(2001, 3, 12))
            )
        )
    }

    @Test
    fun `a record announced for later waits for its day`() {
        assertEquals(emptyList<String>(), candidates(record("1", "Soon", on = today.plusDays(1))))
    }

    @Test
    fun `compilations and types nobody knows are not releases`() {
        assertEquals(
            emptyList<String>(),
            candidates(record("1", "Songs", type = "compile"), record("2", "Songs", type = "hologram"))
        )
    }

    @Test
    fun `an old record under a new sleeve is not news`() {
        val reissues = listOf(
            "Aftermath (2026 Remaster)",
            "Rumours - Remastered 2026",
            "Parachutes (25th Anniversary Edition)",
            "Homework (Réédition)",
            "The Very Best Of Prince",
            "Greatest Hits"
        )
        reissues.forEachIndexed { index, title ->
            assertEquals(title, emptyList<String>(), candidates(record("$index", title)))
        }
    }

    @Test
    fun `an album delivered again counts from its first delivery`() {
        assertEquals(
            emptyList<String>(),
            candidates(record("9", "Discovery"), record("1", "Discovery", on = LocalDate.of(2001, 3, 12)))
        )
    }

    @Test
    fun `clean and explicit versions out the same day are one release`() {
        assertEquals(listOf("10"), candidates(record("11", "Loud (Explicit)"), record("10", "Loud")))
    }

    @Test
    fun `an album is news even when a single by its name was`() {
        val single = record("1", "Loud", type = "single")
        val album = record("2", "Loud")
        assertEquals(listOf("1", "2"), candidates(single, album))
        assertEquals(listOf("2"), candidates(single, album, known = setOf(key(ReleaseKind.SINGLE, "Loud"))))
    }

    @Test
    fun `a record already looked at is not looked at again under a new number`() {
        val known = setOf(key(ReleaseKind.ALBUM, "Loud"))
        assertEquals(emptyList<String>(), candidates(record("2", "Loud"), known = known))
    }

    @Test
    fun `the year in the recording codes tells new songs from old`() {
        assertTrue(hasNew("FRZ032600212"))
        assertTrue("recorded last December", hasNew("FR-Z03-25-00212"))
        assertFalse("Wham! repackaged", hasNew("GBBBM8400019", "GBBBM8600021"))
        assertFalse("recorded in 1999, not 2099", hasNew("USRC19900001"))
    }

    @Test
    fun `one new song among old ones makes a record new`() {
        assertTrue(hasNew("GBBBM8400019", "GBBBM2600001"))
    }

    @Test
    fun `codes that say nothing do not condemn a record`() {
        assertTrue(hasNew())
        assertTrue(hasNew("not a code"))
    }

    @Test
    fun `a record's kind is the word Deezer uses`() {
        assertEquals(ReleaseKind.EP, ReleaseRules.kindOf(record("1", "x", type = "ep")))
        assertNull(ReleaseRules.kindOf(record("1", "x", type = "compile")))
    }

    private fun key(kind: ReleaseKind, title: String) = RecordKey(kind, ReleaseRules.titleKey(title))

    private fun hasNew(vararg codes: String) = ReleaseRules.hasNewRecordings(codes.toList(), today)

    private fun candidates(vararg records: DeezerRecord, known: Set<RecordKey> = emptySet()) =
        ReleaseRules.candidates(records.toList(), since, today, known).map { it.id }

    private fun record(id: String, title: String, type: String = "album", on: LocalDate = today.minusDays(2)) =
        DeezerRecord(id, title, type, on, coverUrl = null)
}
