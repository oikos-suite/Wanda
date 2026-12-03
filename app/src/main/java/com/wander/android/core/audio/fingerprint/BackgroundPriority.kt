package com.wander.android.core.audio.fingerprint

import android.os.Process

/**
 * Runs [block] on the calling thread at background priority, then puts the thread's priority back.
 *
 * A decode is seconds of steady work on one core. On the shared I/O threads it ran at the same
 * priority as everything the app does for the screen, so a track being measured while the user
 * scrolled took frames away from the scroll. At background priority the scheduler hands it only
 * what the foreground leaves over; the decode finishes a little later and nothing else notices.
 */
internal inline fun <T> atBackgroundPriority(block: () -> T): T {
    val thread = Process.myTid()
    val before = Process.getThreadPriority(thread)
    Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
    try {
        return block()
    } finally {
        Process.setThreadPriority(before)
    }
}
