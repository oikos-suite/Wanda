package com.wander.android.core.crash

/**
 * The few exception messages worth keeping, and safe to.
 *
 * A message is free text: this app's own and its libraries' hold addresses, paths, search words and
 * track titles. All of them are dropped, except three that the runtime writes itself out of class
 * names and numbers. Each is tied to its exception and has to match from end to end.
 */
internal object SafeMessage {
    private const val TYPE = StackLine.CLASS
    private const val MEMBER = """'(?:$TYPE )?$TYPE(?:\((?:$TYPE(?:, $TYPE){0,20})?\))?'"""

    private val NullReference = Regex(
        "Attempt to (?:invoke (?:virtual|interface|direct|super) method|read from field|write to field) " +
            "$MEMBER on a null object reference(?: in method $MEMBER)?"
    )
    private val OutOfBounds = Regex(
        "Index:? -?[0-9]{1,10}(?:, Size: | out of bounds for length )[0-9]{1,10}|" +
            "length=[0-9]{1,10}; index=-?[0-9]{1,10}"
    )
    private val WrongClass = Regex("$TYPE cannot be cast to $TYPE")

    private val rules = mapOf(
        "java.lang.NullPointerException" to NullReference,
        "java.lang.IndexOutOfBoundsException" to OutOfBounds,
        "java.lang.ArrayIndexOutOfBoundsException" to OutOfBounds,
        "java.lang.ClassCastException" to WrongClass
    )

    fun isKeptFor(exception: String): Boolean = exception in rules

    fun keep(exception: String, message: String?): String? =
        message?.takeIf { rules[exception]?.matches(it) == true }
}
