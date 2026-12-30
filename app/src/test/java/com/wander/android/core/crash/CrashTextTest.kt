package com.wander.android.core.crash

import java.io.IOException
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What an exception leaves behind: what broke and where, and nothing it was carrying. */
class CrashTextTest {
    private val at = Instant.parse("2026-12-30T09:35:12.345Z")

    private fun textOf(error: Throwable) = CrashText.of(error, onMainThread = true, version = "1.2.3 (10203)", at)

    private fun assertClean(text: String) = assertEquals("in:\n$text", emptyList<String>(), leaksIn(text))

    @Test
    fun aCrashSaysWhenWhichVersionWhatAndWhere() {
        val lines = textOf(IllegalStateException("gone")).lines()
        assertEquals("When: 2026-12-30T09:35:12Z", lines[0])
        assertEquals("Version: 1.2.3 (10203)", lines[1])
        assertEquals("Thread: main", lines[2])
        assertEquals("java.lang.IllegalStateException", lines[3])
        assertTrue(lines[4], lines[4].startsWith("    at com.wander.android.core.crash.CrashTextTest.aCrashSays"))
        assertTrue(lines[4], Regex("""\(CrashTextTest\.kt:\d+\)$""").containsMatchIn(lines[4]))
    }

    @Test
    fun noMessageGetsThroughWhereverItSits() {
        for (secret in Secrets) {
            val error = IllegalStateException(secret, IOException(secret, NullPointerException(secret))).apply {
                addSuppressed(ClassCastException(secret))
                addSuppressed(IndexOutOfBoundsException(secret).apply { initCause(IOException(secret)) })
            }
            val text = textOf(error)
            assertClean(text)
            assertTrue(text, "Caused by: java.io.IOException\n" in text)
            assertTrue(text, "Caused by: java.lang.NullPointerException\n" in text)
            assertTrue(text, "Suppressed: java.lang.ClassCastException\n" in text)
        }
    }

    /** A cause copies its cause's text into its own message: `java.io.IOException: https://…`. */
    @Test
    fun aMessageMadeOfTheCauseIsDroppedToo() {
        assertClean(textOf(RuntimeException(IOException(Secrets.first()))))
    }

    @Test
    fun aFrameThatIsNotCodeIsLeftOut() {
        for (secret in Secrets) {
            val error = IllegalStateException().apply {
                stackTrace = arrayOf(
                    StackTraceElement("com.wander.Player", "play", secret, 12),
                    StackTraceElement(secret, "play", "Player.kt", 12),
                    StackTraceElement("com.wander.Player", secret, "Player.kt", 12)
                )
            }
            val text = textOf(error)
            assertClean(text)
            assertEquals(
                listOf("    at com.wander.Player.play(Unknown Source)", "    at (left out)", "    at (left out)"),
                text.lines().takeLast(3)
            )
        }
    }

    @Test
    fun aChainThatComesBackOnItselfEnds() {
        val first = IllegalStateException()
        val second = IOException(first)
        first.initCause(second)
        val text = textOf(first)
        assertEquals(text, 1, Regex("Caused by: ").findAll(text).count())
    }

    @Test
    fun aVeryDeepChainKeepsItsTopAndItsRoot() {
        var error: Throwable = ArithmeticException()
        repeat(80) { error = IllegalStateException(Secrets.first(), error) }
        val text = textOf(error)
        assertTrue(text, "    ... 75 causes left out" in text)
        assertTrue(text, "Caused by: java.lang.ArithmeticException" in text)
        assertTrue("${text.length}", text.length < 24_001)
        assertClean(text)
    }

    @Test
    fun aStackOverflowStaysSmall() {
        fun deeper(n: Int): Int = deeper(n + 1) + 1
        val error = runCatching { deeper(0) }.exceptionOrNull()!!
        val text = textOf(error)
        assertTrue(text, text.lines().last().endsWith("more left out"))
        assertTrue("${text.lines().size}", text.lines().size < 70)
    }

    /** The runtime's own messages, made of class names and numbers, are the only ones kept. */
    @Test
    fun theRuntimesOwnMessagesAreKept() {
        val kept = listOf(
            NullPointerException(
                "Attempt to invoke virtual method 'int java.lang.String.length()' on a null object reference"
            ),
            NullPointerException(
                "Attempt to read from field 'long a0.b.c' on a null object reference " +
                    "in method 'void a0.d.e(a0.b, int[])'"
            ),
            IndexOutOfBoundsException("Index 5 out of bounds for length 3"),
            ArrayIndexOutOfBoundsException("length=3; index=-1"),
            ClassCastException("java.lang.Integer cannot be cast to a0.b")
        )
        for (error in kept) {
            assertTrue(textOf(error), "${error.javaClass.name}: ${error.message}\n" in textOf(error))
        }
    }

    @Test
    fun aRuntimeMessageHasToBeOneFromEndToEnd() {
        val sentence = "Attempt to invoke virtual method 'int a.b()' on a null object reference"
        val near = listOf(
            NullPointerException("$sentence: https://music.example.org"),
            NullPointerException("https://music.example.org $sentence"),
            NullPointerException("Attempt to invoke virtual method 'L’Aigle noir' on a null object reference"),
            NullPointerException("$sentence\nBarbara"),
            ClassCastException("L’Aigle noir cannot be cast to a0.b"),
            // Right words, wrong exception: this one was written by an app.
            IllegalStateException(sentence)
        )
        for (error in near) {
            val text = textOf(error)
            assertClean(text)
            assertFalse(text, "Attempt" in text)
        }
    }

    @Test
    fun aMessageThatCannotBeReadDoesNotStopTheRest() {
        class Broken : RuntimeException() {
            override val message: String get() = error("no message")
        }
        assertTrue("Broken" in textOf(Broken()))
    }

    @Test
    fun aStoredCrashReadsBackAsItWasWritten() {
        val error = IllegalStateException(IOException().apply { addSuppressed(IndexOutOfBoundsException()) })
        val text = textOf(error)
        assertEquals(text, CrashText.reread(text))
    }

    /** What another version may have written, or a damaged file holds, passes the same rules. */
    @Test
    fun aStoredCrashIsRedactedAgain() {
        // A lone word on a line of its own could be a class: only the writing can keep that one out.
        for (secret in Secrets.filterNot { '\n' in it }) {
            val stored = "Thread: OkHttp $secret\njava.io.IOException: $secret\n    at a.b($secret)\n$secret"
            val text = CrashText.reread(stored)
            assertClean(text)
            assertTrue(text, "java.io.IOException" in text.lines())
        }
    }
}
