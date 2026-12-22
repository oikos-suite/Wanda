package com.wander.android.resources

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * What a screen says comes from the string resources, never from the code or from an exception:
 * both would be English whatever the app's language, and an exception can name a host or a path.
 */
class ScreenTextTest {
    private val screens = File("src/main/java/com/wander/android/ui").walk().filter { it.extension == "kt" }.toList()

    @Test
    fun noScreenHasASentenceWrittenInTheCode() {
        val sentence = Regex("""(\bText\(|\btext = |\btitle = |contentDescription = |\?: |else )"[A-Z][a-z]""")
        assertEquals(emptyList<String>(), linesMatching(sentence))
    }

    @Test
    fun noScreenShowsAnExceptionsOwnText() {
        val rawMessage = Regex("""\b(it|e|error|cause|failure|exceptionOrNull\(\))\??\.(localizedMessage|message)\b""")
        assertEquals(emptyList<String>(), linesMatching(rawMessage))
    }

    private fun linesMatching(pattern: Regex): List<String> = screens.flatMap { file ->
        file.readLines()
            .filterNot { it.trimStart().startsWith("*") || it.trimStart().startsWith("//") || "Log." in it }
            .filter(pattern::containsMatchIn)
            .map { "${file.name}: ${it.trim()}" }
    }
}
