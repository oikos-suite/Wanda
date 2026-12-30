package com.wander.android.core.crash

/**
 * The only shapes a stack trace line may take in a crash file or a bug report.
 *
 * Nothing here looks for secrets to take out: a list of what an address or a token looks like is
 * never complete. A line is rebuilt from the parts recognised in it (a class, a method, a source
 * file of ours, a line number), all of them names fixed when the code was compiled, and a line that
 * does not take that shape is replaced by [LEFT_OUT].
 *
 * Every class of characters is spelled out: on Android `\w` and `\d` also match other alphabets.
 */
internal object StackLine {
    /** A class name, nested, generated or an array of one. */
    const val CLASS = """[A-Za-z0-9_$.\-]{1,200}(?:<[A-Za-z0-9_$.\-]{1,200}>|(?:\[\]){1,4})?"""
    const val LEFT_OUT = "    at (left out)"

    private const val METHOD = """<init>|<clinit>|[A-Za-z0-9_$\-]{1,160}"""
    private val Type = Regex(CLASS)
    private val Method = Regex(METHOD)
    private val Frame = Regex("""\s*at ($CLASS)\.($METHOD)\(([^()]{0,200}?)(?::([0-9]{1,9}))?\)\s*""")
    private val SourceFile = Regex("""[A-Za-z0-9_$\-]{1,120}\.(?:kt|java)|SourceFile""")
    private const val NATIVE = "Native Method"
    private const val UNKNOWN = "Unknown Source"

    fun of(frame: StackTraceElement): String {
        if (!Type.matches(frame.className) || !Method.matches(frame.methodName)) return LEFT_OUT
        val source = if (frame.isNativeMethod) NATIVE else frame.fileName ?: UNKNOWN
        return line(frame.className, frame.methodName, source, frame.lineNumber.takeIf { it >= 0 })
    }

    /** [printed], a frame as the platform or [of] prints it, rebuilt from what is recognised in it. */
    fun clean(printed: String): String {
        val frame = Frame.matchEntire(printed) ?: return LEFT_OUT
        val (type, method, source) = frame.destructured
        return line(type, method, source, frame.groupValues.last().toIntOrNull())
    }

    private fun line(type: String, method: String, source: String, number: Int?): String {
        val file = when {
            source.equals(NATIVE, ignoreCase = true) -> NATIVE
            // R8 names every file after its mapping. The id is said once, in the header, and
            // `retrace` reads the frame just as well under R8's older name for it.
            ObfuscationMap.idIn(source) != null -> "SourceFile"
            SourceFile.matches(source) || source == UNKNOWN -> source
            // The number after a name that is not a file's may not be a line's: a port, for one.
            else -> return "    at $type.$method($UNKNOWN)"
        }
        return "    at $type.$method($file${if (number == null || file == NATIVE) "" else ":$number"})"
    }
}
