package com.wander.android.data.sources.navidrome

import com.wander.android.core.network.HttpClientFactory
import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.LyricsData
import com.wander.android.data.model.LyricsSyncType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Answers in the shape of the specification's own examples, read as lyrics. */
class EnhancedLyricsTest {

    @Test
    fun `syllables of a line in Korean are found by their bytes, the spaces between them left out`() {
        val line = read(
            entry(
                """{"start":2747,"end":6214,"value":"눈을 뜬 순간"}""",
                """{"index":0,"start":2747,"end":6214,"value":"눈을 뜬 순간","cue":[
                    {"start":2747,"end":3018,"value":"눈","byteStart":0,"byteEnd":2},
                    {"start":3018,"end":3179,"value":"을","byteStart":3,"byteEnd":5},
                    {"start":3179,"end":3582,"value":" ","byteStart":6,"byteEnd":6},
                    {"start":3582,"end":4100,"value":"뜬","byteStart":7,"byteEnd":9},
                    {"start":4100,"end":4500,"value":" ","byteStart":10,"byteEnd":10},
                    {"start":4500,"end":5200,"value":"순","byteStart":11,"byteEnd":13},
                    {"start":5200,"end":6214,"value":"간","byteStart":14,"byteEnd":16}]}"""
            )
        ).lines.single()

        assertEquals(listOf("눈" to 0, "을" to 1, "뜬" to 3, "순" to 5, "간" to 6), line.words.map { it.text to it.at })
        assertEquals(listOf(2747L, 3018L, 3582L, 4500L, 5200L), line.words.map { it.startMs })
        assertEquals(listOf(3018L, 3179L, 4100L, 5200L, 6214L), line.words.map { it.endMs })
    }

    @Test
    fun `accents and emoji take more bytes than letters`() {
        val line = read(
            entry(
                """{"start":0,"value":"Été 👩‍🚀 là"}""",
                """{"index":0,"value":"Été 👩‍🚀 là","cue":[
                    {"start":0,"end":400,"value":"Été ","byteStart":0,"byteEnd":5},
                    {"start":400,"end":900,"value":"👩‍🚀 ","byteStart":6,"byteEnd":17},
                    {"start":900,"end":1200,"value":"là","byteStart":18,"byteEnd":20}]}"""
            )
        ).lines.single()
        assertEquals(listOf("Été", "👩‍🚀", "là"), line.written())
        assertEquals(listOf("Été", "👩‍🚀", "là"), line.words.map { it.text })
    }

    @Test
    fun `a word that repeats an untimed one is placed where the server says`() {
        val line = read(
            entry(
                """{"start":0,"value":"Oh love love me tonight"}""",
                """{"index":0,"value":"Oh love love me tonight","cue":[
                    {"start":0,"end":300,"value":"Oh","byteStart":0,"byteEnd":1},
                    {"start":900,"end":1300,"value":"love","byteStart":8,"byteEnd":11},
                    {"start":1300,"end":1600,"value":"me","byteStart":13,"byteEnd":14},
                    {"start":1600,"end":2400,"value":"tonight","byteStart":16,"byteEnd":22}]}"""
            )
        ).lines.single()
        assertEquals(listOf(0, 8, 13, 16), line.words.map { it.at })
    }

    @Test
    fun `cues without an end last until the next one, and the last until about when it is said`() {
        val cues = """{"index":0,"end":1500,"value":"Never gone","cue":[
            {"start":1000,"value":"Never ","byteStart":0,"byteEnd":5},
            {"start":1500,"value":"gone","byteStart":6,"byteEnd":9}]}"""
        val alone = read(entry("""{"start":1000,"value":"Never gone"}""", cues))
        assertEquals(listOf(1500L, 1880L), alone.lines[0].words.map { it.endMs })

        val followed = read(entry("""{"start":1000,"value":"Never gone"},{"start":1700,"value":"Now"}""", cues))
        assertEquals(listOf(1500L, 1700L), followed.lines[0].words.map { it.endMs })
    }

    @Test
    fun `a last word stretched to the next line is not lit across the solo between them`() {
        val lyrics = read(
            entry(
                """{"start":0,"value":"So long"},{"start":30000,"value":"Back"}""",
                """{"index":0,"end":30000,"value":"So long","cue":[
                    {"start":0,"end":500,"value":"So ","byteStart":0,"byteEnd":2},
                    {"start":500,"end":30000,"value":"long","byteStart":3,"byteEnd":6}]}"""
            )
        )
        assertEquals(listOf(500L, 2000L), lyrics.lines[0].words.map { it.endMs })
        assertTrue(lyrics.lines[1].words.isEmpty())
    }

    @Test
    fun `two singers of one line are timed together, in the line as it is written`() {
        val line = read(
            entry(
                """{"start":1000,"value":"Hello (echo) you"}""",
                """{"index":0,"agentId":"lead","value":"Hello  you","cue":[
                    {"start":1000,"end":1400,"value":"He","byteStart":0,"byteEnd":1},
                    {"start":1400,"end":1800,"value":"llo","byteStart":2,"byteEnd":4},
                    {"start":2400,"end":2800,"value":"you","byteStart":7,"byteEnd":9}]},
                   {"index":0,"agentId":"backing","value":"(echo)","cue":[
                    {"start":2000,"end":2500,"value":"(echo)","byteStart":0,"byteEnd":5}]}"""
            )
        ).lines.single()
        assertEquals(listOf("He", "llo", "(echo)", "you"), line.written())
        assertEquals(listOf(1000L, 1400L, 2000L, 2400L), line.words.map { it.startMs })
    }

    @Test
    fun `a second voice sung out of the written order leaves the lead's timing alone`() {
        val line = read(
            entry(
                """{"start":1000,"value":"You and (ooh)"}""",
                """{"index":0,"agentId":"lead","value":"You and ","cue":[
                    {"start":1000,"end":1800,"value":"You ","byteStart":0,"byteEnd":3},
                    {"start":1800,"end":2400,"value":"and","byteStart":4,"byteEnd":6}]},
                   {"index":0,"agentId":"backing","value":"(ooh)","cue":[
                    {"start":1100,"end":3000,"value":"(ooh)","byteStart":0,"byteEnd":4}]}"""
            )
        ).lines.single()
        assertEquals(listOf("You", "and"), line.written())
    }

    @Test
    fun `a wrong cue costs its own line's word timing and nothing else`() {
        val good = """{"index":0,"value":"One","cue":[
            {"start":0,"end":500,"value":"One","byteStart":0,"byteEnd":2}]}"""
        val wrong = listOf(
            // Half of a letter, past the end, backwards, another word, before the one before it.
            """{"start":1000,"value":"é","byteStart":0,"byteEnd":0}""",
            """{"start":1000,"value":"été","byteStart":0,"byteEnd":9}""",
            """{"start":1000,"value":"été","byteStart":4,"byteEnd":0}""",
            """{"start":1000,"value":"mer","byteStart":0,"byteEnd":4}""",
            """{"start":1000,"end":900,"value":"été","byteStart":0,"byteEnd":4}""",
            // Not numbers, not there, not an object.
            """{"start":"soon","value":"été","byteStart":0,"byteEnd":4}""",
            """{"start":1000,"value":"été","byteStart":0,"byteEnd":99999999999999}""",
            """{"start":1000,"value":"été"}""",
            "7"
        ).map { """{"index":1,"value":"été","cue":[$it]}""" } +
            """{"index":1,"value":"mer","cue":[{"start":1000,"value":"mer","byteStart":0,"byteEnd":2}]}""" +
            """{"index":1,"value":"été","cue":3}""" +
            """{"index":1}""" +
            """{"index":9,"value":"été","cue":[]}""" +
            "null"

        for (cueLine in wrong) {
            val lyrics = read(entry("""{"start":0,"value":"One"},{"start":1000,"value":"été"}""", "$good,$cueLine"))
            assertEquals(cueLine, listOf(listOf("One"), emptyList()), lyrics.lines.map { it.written() })
            assertEquals(cueLine, LyricLine(1000L, "été"), lyrics.lines[1])
        }
    }

    @Test
    fun `the words sung are chosen over a translation and a pronunciation guide`() {
        val answer = listOf(
            """{"kind":"translation","lang":"eng","synced":true,"line":[{"start":0,"value":"Eyes"}]}""",
            """{"kind":"pronunciation","lang":"ko-Latn","synced":true,"line":[{"start":0,"value":"nun"}]}""",
            """{"kind":"main","lang":"ko","synced":true,"line":[{"start":0,"value":"눈"}]}"""
        )
        assertEquals("눈", read(answer.joinToString(",")).lines.single().text)
        assertNull(enhancedLyrics("navidrome:1", entries(answer.take(2).joinToString(",")), "Subsonic"))
    }

    @Test
    fun `of the same words twice, the timed ones are taken, and otherwise the first`() {
        val plain = """{"lang":"eng","synced":false,"line":[{"value":"One"}]}"""
        val timed = """{"lang":"eng","synced":true,"line":[{"start":0,"value":"One"}]}"""
        val french = """{"lang":"fra","synced":true,"line":[{"start":0,"value":"Un"}]}"""
        assertTrue(read("$plain,$timed").isSynced)
        assertEquals("One", read("$plain,$french").lines.single().text)
    }

    @Test
    fun `lyrics with no cue stay synced by line, and untimed ones untimed`() {
        val lines = read(entry("""{"start":0,"value":"One"},{"start":900,"value":"Two"}""", ""))
        assertEquals(LyricsSyncType.LINE_SYNCED, lines.syncType)
        assertEquals(listOf(0L, 900L), lines.lines.map { it.timestampMs })
        assertEquals(LyricsSyncType.NONE, read("""{"synced":false,"line":[{"value":"One"}]}""").syncType)
    }

    @Test
    fun `the offset moves the lines and their words together`() {
        val lyrics = read(
            """{"synced":true,"offset":-100,"line":[{"start":1000,"value":"One"}],"cueLine":[
                {"index":0,"value":"One","cue":[{"start":1000,"end":1400,"value":"One","byteStart":0,"byteEnd":2}]}]}"""
        )
        val line = lyrics.lines.single()
        assertEquals(listOf(1100L, 1100L, 1500L), listOf(line.timestampMs, line.words[0].startMs, line.words[0].endMs))
    }

    private fun LyricLine.written() = words.map { word -> text.substring(word.at!!, word.at!! + word.text.length) }

    private fun entry(lines: String, cueLines: String) =
        """{"kind":"main","lang":"und","synced":true,"line":[$lines],"cueLine":[$cueLines]}"""

    private fun read(entries: String): LyricsData = enhancedLyrics("navidrome:1", entries(entries), "Subsonic")!!

    private fun entries(entries: String): List<SubsonicStructuredLyrics> =
        HttpClientFactory.jsonConfig
            .decodeFromString<SubsonicLyricsList>("""{"structuredLyrics":[$entries]}""")
            .structuredLyrics.orEmpty()
}
