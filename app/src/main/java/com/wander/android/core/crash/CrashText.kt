package com.wander.android.core.crash

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Collections
import java.util.IdentityHashMap

/**
 * A crash as text: when, in which version, and the exceptions with their stack traces.
 *
 * What goes in is decided by [StackLine] and [SafeMessage]; nothing else of the exception or of its
 * thread is copied. A thread's name in particular is not: OkHttp puts the server's address in it.
 */
internal object CrashText {
    private val Header = Regex("(?:When|Version|Thread): [A-Za-z0-9 .:(),-]{1,160}")
    private val ExceptionLine = Regex("(Caused by: |Suppressed: |)(${StackLine.CLASS})(?:: (.*))?")
    private val Count = Regex(" {4}\\.\\.\\. [0-9]{1,9} (?:more|causes) left out")

    fun of(error: Throwable, onMainThread: Boolean, version: String, at: Instant): String = buildList {
        add("When: ${at.truncatedTo(ChronoUnit.SECONDS)}")
        add("Version: $version")
        add("Thread: ${if (onMainThread) "main" else "background"}")
        addAll(exceptions(error))
    }.joinToString("\n").take(MAX_CHARS)

    /**
     * A stored crash, line by line through the same rules it was written with: a file from an
     * earlier version, or a damaged one, gets no further than one written now. The one thing it cannot
     * tell is a lone word standing where a class name goes, which is why writing is strict first.
     */
    fun reread(stored: String): String = stored.lineSequence().filter(String::isNotBlank).mapNotNull { line ->
        when {
            Header.matches(line) || Count.matches(line) -> line
            line.startsWith("    at ") -> StackLine.clean(line)
            else -> ExceptionLine.matchEntire(line)?.destructured?.let { (role, type, message) ->
                role + named(type, message.ifEmpty { null })
            }
        }
    }.joinToString("\n")

    private fun exceptions(error: Throwable): List<String> = buildList {
        val chain = causes(error)
        // The first exceptions say what broke and the last one why; a longer chain loses its middle.
        val skipped = (chain.size - MAX_CAUSES).coerceAtLeast(0)
        chain.forEachIndexed { index, cause ->
            if (index in FIRST_CAUSES until FIRST_CAUSES + skipped) {
                if (index == FIRST_CAUSES) add("    ... $skipped causes left out")
                return@forEachIndexed
            }
            add((if (index == 0) "" else "Caused by: ") + named(cause))
            val parent = chain.getOrNull(index - 1)?.stackTrace ?: emptyArray()
            addAll(frames(cause.stackTrace, parent, if (index == 0) MAX_FRAMES else MAX_CAUSE_FRAMES))
            cause.suppressed.take(MAX_SUPPRESSED).forEach { suppressed ->
                add("Suppressed: " + named(suppressed))
                addAll(frames(suppressed.stackTrace, cause.stackTrace, MAX_SUPPRESSED_FRAMES))
            }
        }
    }

    private fun named(error: Throwable): String = error.javaClass.name.let { type ->
        // Only read where it could be kept: another exception's message is code that can fail too.
        named(type, if (SafeMessage.isKeptFor(type)) error.message else null)
    }

    private fun named(type: String, message: String?): String =
        type + SafeMessage.keep(type, message)?.let { ": $it" }.orEmpty()

    /** [error] and its causes, stopping where the chain comes back on itself or runs too deep. */
    private fun causes(error: Throwable): List<Throwable> {
        val seen = Collections.newSetFromMap(IdentityHashMap<Throwable, Boolean>())
        return generateSequence(error) { it.cause }.takeWhile { seen.add(it) }.take(MAX_DEPTH).toList()
    }

    /** The top of [trace], without the end it shares with [parent], which is already printed. */
    private fun frames(trace: Array<StackTraceElement>, parent: Array<StackTraceElement>, limit: Int): List<String> {
        val shared = trace.reversed().zip(parent.reversed()).takeWhile { (mine, its) -> mine == its }.size
        val shown = minOf(trace.size - shared, limit)
        return trace.take(shown).map(StackLine::of) +
            listOfNotNull("    ... ${trace.size - shown} more left out".takeIf { shown < trace.size })
    }

    private const val MAX_CHARS = 24_000
    private const val MAX_DEPTH = 100
    private const val MAX_CAUSES = 6
    private const val FIRST_CAUSES = 3
    private const val MAX_FRAMES = 60
    private const val MAX_CAUSE_FRAMES = 25
    private const val MAX_SUPPRESSED = 3
    private const val MAX_SUPPRESSED_FRAMES = 10
}
