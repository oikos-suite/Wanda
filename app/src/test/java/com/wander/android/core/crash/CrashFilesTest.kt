package com.wander.android.core.crash

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val directory by lazy { File(folder.root, "crashes") }
    private val files by lazy { CrashFiles { directory } }

    private fun crash(n: Int) = "a0.Crash$n"

    @Test
    fun nothingKeptReadsAsNothing() {
        assertEquals(emptyList<String>(), files.read())
        files.deleteAll()
        assertTrue("Looking must not create the folder", !directory.exists())
    }

    @Test
    fun onlyTheNewestFewAreKeptNewestFirst() {
        for (n in 1..9) files.add(crash(n), atMillis = n * 1_000L)
        assertEquals(listOf(crash(9), crash(8), crash(7)), files.read())
        assertEquals(CrashFiles.KEPT, directory.list()?.size)
    }

    /** With the clock put back, the crash that just happened looks older than those on file. */
    @Test
    fun theCrashThatJustHappenedIsAlwaysKept() {
        for (n in 1..3) files.add(crash(n), atMillis = 9_000L + n)
        files.add(crash(4), atMillis = 5L)
        assertEquals(listOf(crash(3), crash(2), crash(4)), files.read())
    }

    @Test
    fun deletingLeavesNone() {
        files.add(crash(1), atMillis = 1)
        files.add(crash(2), atMillis = 2)
        files.deleteAll()
        assertEquals(emptyList<String>(), files.read())
        assertEquals(0, directory.list()?.size)
    }

    @Test
    fun whatIsReadIsRedactedAgain() {
        directory.mkdirs()
        File(directory, "1.txt").writeText("java.io.IOException: ${Secrets.first()}")
        assertEquals(listOf("java.io.IOException"), files.read())
    }
}
