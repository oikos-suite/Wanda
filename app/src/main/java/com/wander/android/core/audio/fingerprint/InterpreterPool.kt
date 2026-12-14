package com.wander.android.core.audio.fingerprint

import org.tensorflow.lite.Interpreter

/**
 * The embedding model's interpreters, one per lane of work that may run at once.
 *
 * A single interpreter used to serve everything behind a lock, at two threads. The model takes one
 * second of audio per call and cannot be batched — its graph pins the batch to one, so a resized
 * input still returns a single row — which leaves parallel interpreters as the lever. Measured on
 * the real model: four one-thread interpreters embed 2.3 times as many segments per second as one
 * two-thread interpreter, and 1.8 times as many as one interpreter given all four cores, because
 * a single call is too small to keep several threads busy.
 *
 * Each interpreter holds about 120 MB of working memory, measured, whatever its thread count. So
 * lanes are a budget the caller sets from the device it is on (see `AnalysisLanes`), and an
 * interpreter is built only when a lane actually needs one and dropped when the lanes shrink.
 *
 * One lane keeps today's shape — a two-thread interpreter — so a phone off the charger, or the
 * recogniser listening to a clip, costs exactly what it did.
 */
internal class InterpreterPool(private val build: (threads: Int) -> Interpreter) {

    private class Lane(val interpreter: Interpreter, val threads: Int)

    private val lock = Object()
    private val idle = ArrayDeque<Lane>()
    private var created = 0
    private var lanes = 1

    /** How many interpreters may exist at once. Idle ones of the wrong shape are closed now. */
    fun resize(count: Int) {
        val wanted = count.coerceAtLeast(1)
        synchronized(lock) {
            if (wanted == lanes) return
            lanes = wanted
            val stale = idle.filter { it.threads != threadsFor(wanted) }
            stale.forEach { it.interpreter.close() }
            idle.removeAll(stale)
            created -= stale.size
            while (idle.size > wanted) {
                idle.removeLast().interpreter.close()
                created--
            }
            lock.notifyAll()
        }
    }

    /** Runs [block] with an interpreter of its own, waiting for one if every lane is busy. */
    fun <T> withInterpreter(block: (Interpreter) -> T): T {
        val lane = acquire()
        try {
            return block(lane.interpreter)
        } finally {
            release(lane)
        }
    }

    private fun acquire(): Lane {
        val threads: Int
        synchronized(lock) {
            while (true) {
                idle.removeFirstOrNull()?.let { return it }
                if (created < lanes) break
                lock.wait()
            }
            created++
            threads = threadsFor(lanes)
        }
        // Built outside the lock: mapping the model and planning its tensors takes a moment, and
        // the other lanes should not wait on it.
        // A build that throws gives its place back, so a lane waiting in the loop above can try.
        var built = false
        try {
            return Lane(build(threads), threads).also { built = true }
        } finally {
            if (!built) {
                synchronized(lock) {
                    created--
                    lock.notifyAll()
                }
            }
        }
    }

    private fun release(lane: Lane) {
        synchronized(lock) {
            if (lane.threads != threadsFor(lanes) || idle.size >= lanes || created > lanes) {
                lane.interpreter.close()
                created--
            } else {
                idle.addLast(lane)
            }
            lock.notifyAll()
        }
    }

    private fun threadsFor(lanes: Int): Int = if (lanes == 1) SOLO_THREADS else 1

    private companion object {
        /** A lone interpreter's threads: what the embedder always used before lanes existed. */
        const val SOLO_THREADS = 2
    }
}
