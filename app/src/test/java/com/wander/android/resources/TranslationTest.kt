package com.wander.android.resources

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Test
import org.w3c.dom.Element

/**
 * Holds the two languages the app is written in together: nothing half-translated, no argument
 * lost on the way, and French that is typeset and worded one way throughout. The words themselves
 * are listed in docs/dev/android/localization.md.
 */
class TranslationTest {
    private val english = read("src/main/res/values")
    private val french = read("src/main/res/values-fr")

    @Test
    fun everyStringExistsInBothLanguages() {
        assertEquals("missing in French", emptySet<String>(), english.keys - french.keys)
        assertEquals("only in French", emptySet<String>(), french.keys - english.keys)
    }

    @Test
    fun aTranslationTakesTheArgumentsOfItsOriginal() {
        val wrong = english.keys.intersect(french.keys).filter { key ->
            val expected = arguments(english.getValue(key).last())
            french.getValue(key).any { !expected.containsAll(arguments(it)) } ||
                arguments(french.getValue(key).last()) != expected
        }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun frenchIsTypesetAsFrench() {
        val typewriter = Regex("[a-zà-ÿ]\\\\?'|\\\\\"| [:;!?»]|« |\\.\\.\\.", RegexOption.IGNORE_CASE)
        assertEquals(emptyList<String>(), frenchMatching(typewriter))
    }

    @Test
    fun frenchCallsEachThingByOneName() {
        val banned = listOf(
            "réglages?", "chansons?", "morceaux?", "jaquettes?", "mesurer", "listes? de lecture", "files? de lecture",
            "appuy?i?e[rz]?", "cliquer?"
        ).joinToString("|", prefix = "\\b(", postfix = ")\\b").toRegex(RegexOption.IGNORE_CASE)
        assertEquals(emptyList<String>(), frenchMatching(banned))
    }

    @Test
    fun aRowsSecondLineEndsInAFullStopOnlyWhenItIsSeveralSentences() {
        val several = Regex("[.!?]\\s+\\S")
        val wrong = listOf(english, french).flatMap { language ->
            language.filterKeys { it.endsWith("_sub") || it.endsWith("_subtitle") }.values.flatten()
        }.filter { !it.endsWith("?") && !it.endsWith("…") && several.containsMatchIn(it) != it.endsWith(".") }
        assertEquals(emptyList<String>(), wrong)
    }

    @Test
    fun englishApostrophesAreCurly() {
        assertEquals(emptyList<String>(), english.filterValues { texts -> texts.any { "'" in it } }.keys.toList())
    }

    private fun frenchMatching(pattern: Regex): List<String> =
        french.flatMap { (key, values) -> values.filter(pattern::containsMatchIn).map { "$key: $it" } }

    /** What [text] takes, as position and type: "%2$s" and a lone "%s" are both one argument. */
    private fun arguments(text: String): Set<Pair<String, Char>> =
        ARGUMENT.findAll(text).map { (it.groupValues[1].ifEmpty { "1" }) to it.value.last() }.toSet()

    /** Every string and plural in [directory], by name, with a plural's forms in the order they are written. */
    private fun read(directory: String): Map<String, List<String>> {
        val factory = DocumentBuilderFactory.newInstance()
        val files = File(directory).listFiles { file -> file.name.startsWith("strings") }.orEmpty()
        return files.flatMap { file ->
            val root = factory.newDocumentBuilder().parse(file).documentElement
            root.children().filter { it.getAttribute("translatable") != "false" }.map { entry ->
                val forms = entry.children()
                entry.getAttribute("name") to if (forms.isEmpty() || entry.tagName == "string") {
                    listOf(entry.textContent)
                } else {
                    forms.map(Element::getTextContent)
                }
            }
        }.toMap()
    }

    private fun Element.children(): List<Element> =
        (0 until childNodes.length).map(childNodes::item).filterIsInstance<Element>()

    private companion object {
        val ARGUMENT = Regex("%(\\d+)?\\$?(?:\\.\\d+)?[dsf]")
    }
}
