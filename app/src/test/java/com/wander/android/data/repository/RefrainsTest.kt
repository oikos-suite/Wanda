package com.wander.android.data.repository

import com.wander.android.data.model.LyricLine
import com.wander.android.data.model.Refrain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RefrainsTest {

    private val chorus = listOf("Under the low moon", "we drift and we fall", "Under the low moon", "nothing at all")

    /**
     * Verse, chorus, verse, chorus, bridge, and a last chorus cut to its first two lines that rings
     * on to the end of the track; ten seconds a line.
     */
    private val song = listOf("Salt on the window", "the tide coming in") + chorus +
        listOf("Lights on the harbour", "the boats coming home") + chorus +
        listOf("And if I stay", "") + chorus.take(2)

    @Test
    fun theRefrainIsTheRunOfLinesSungAgainAndAgain() {
        val refrains = Refrains.of(lines(song), offsetMs = 0, durationMs = 200_000)

        assertEquals(
            listOf(Refrain(20_000, 60_000), Refrain(80_000, 120_000), Refrain(140_000, 200_000)),
            refrains
        )
    }

    @Test
    fun theLastOneRunsToTheEndOfTheTrack() {
        val refrains = Refrains.of(lines(chorus + chorus), offsetMs = 0, durationMs = 95_000)

        assertEquals(listOf(Refrain(0, 40_000), Refrain(40_000, 95_000)), refrains)
    }

    @Test
    fun theTracksLyricCorrectionMovesThem() {
        val refrains = Refrains.of(lines(song), offsetMs = 1_500, durationMs = 200_000)

        assertEquals(Refrain(21_500, 61_500), refrains.first())
    }

    @Test
    fun caseAndPunctuationDoNotHideARepeat() {
        val shouted = listOf("Hey, you!", "Come back home") + listOf("verse") + listOf("HEY YOU", "come back home.")

        assertEquals(2, Refrains.of(lines(shouted), offsetMs = 0, durationMs = 60_000).size)
    }

    @Test
    fun lyricsThatNeverRepeatHaveNoRefrain() {
        val ballad = List(12) { "line number $it" }

        assertTrue(Refrains.of(lines(ballad), offsetMs = 0, durationMs = 120_000).isEmpty())
    }

    private fun lines(texts: List<String>) = texts.mapIndexed { index, text -> LyricLine(index * 10_000L, text) }
}
