package com.wander.android.core.crash

/**
 * What the main thread was doing when Android called the app frozen, out of the trace it kept.
 *
 * That trace is every thread of the process with its name, plus the command line, the install path
 * and the memory figures. Only three things are read from it, each through [StackLine] or a pattern
 * of its own: a thread's state, its frames, and the locks it holds or waits for. Threads go by
 * number, because a name can be anything: OkHttp names its threads after the server they call.
 */
internal object AnrTrace {
    private val Header = Regex("""".*" (?:daemon )?prio=[0-9]+ tid=([0-9]{1,6}) ([A-Za-z]{1,30})\b.*""")
    private val Lock = Regex(
        """\s*- (waiting to lock|waiting on|sleeping on|locked) <[^>]*> """ +
            """\(a (${StackLine.CLASS})\)(?: held by thread ([0-9]{1,6}))?\s*"""
    )
    private val Native = Regex("""\s*native: #[0-9]+ pc [0-9a-f]+ +(\S+)(?: +\((.*)\))?\s*""")
    private val Library = Regex("""[A-Za-z0-9_.+\-]{1,80}\.(?:so|oat|odex)""")
    private val Symbol = Regex("""[A-Za-z0-9_:~$]{1,120}""")

    /** The main thread, then the one holding the lock it waits for, and so on. Empty if it is not there. */
    fun mainThread(trace: Sequence<String>): List<String> {
        val threads = threads(trace)
        return generateSequence(threads[MAIN]) { waiting -> waiting.waitsFor?.let(threads::get) }
            .take(MAX_THREADS)
            .toList()
            .distinct()
            .flatMap { it.lines() }
    }

    private fun threads(trace: Sequence<String>): Map<Int, StoppedThread> {
        val threads = HashMap<Int, StoppedThread>()
        var current: StoppedThread? = null
        for (line in trace.take(MAX_TRACE_LINES)) {
            val header = Header.matchEntire(line)
            when {
                header != null -> {
                    val (id, state) = header.destructured
                    current = StoppedThread(id.toInt(), state).also { threads[it.id] = it }
                }
                line.isBlank() -> current = null
                else -> current?.add(line)
            }
        }
        return threads
    }

    private class StoppedThread(val id: Int, private val state: String) {
        private val stack = mutableListOf<String>()
        var waitsFor: Int? = null
            private set

        fun add(line: String) {
            if (stack.size >= MAX_STACK) return
            val lock = Lock.matchEntire(line)
            when {
                lock != null -> {
                    val (verb, type, holder) = lock.destructured
                    if (holder.isNotEmpty()) waitsFor = holder.toInt()
                    stack += "    - $verb $type" + if (holder.isEmpty()) "" else ", held by thread $holder"
                }
                line.trimStart().startsWith("at ") -> stack += StackLine.clean(line)
                else -> Native.matchEntire(line)?.destructured?.let { (path, symbol) -> stack += native(path, symbol) }
            }
        }

        fun lines(): List<String> = listOf((if (id == MAIN) "Main thread" else "Thread $id") + ": $state") + stack
    }

    /** The library's own name, never the folder it sits in, and the function without its arguments. */
    private fun native(path: String, symbol: String): String {
        val library = path.substringAfterLast('/').substringAfterLast('!').takeIf(Library::matches) ?: "a library"
        return "    native $library" + Symbol.matchAt(symbol, 0)?.let { " (${it.value})" }.orEmpty()
    }

    /** Android's runtime always numbers the main thread 1. */
    private const val MAIN = 1
    private const val MAX_THREADS = 3
    private const val MAX_STACK = 40
    private const val MAX_TRACE_LINES = 50_000
}
