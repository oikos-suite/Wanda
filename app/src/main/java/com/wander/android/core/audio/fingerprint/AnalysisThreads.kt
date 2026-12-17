package com.wander.android.core.audio.fingerprint

import android.os.Process
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asCoroutineDispatcher

/**
 * The threads the library analysis computes on: decode, features, shape and embedding alike.
 *
 * They run at background priority, which on Android also puts them in the background scheduling
 * group, so they get the cores the screen leaves over. The analysis used to set that priority
 * around the decode only, on a shared I/O thread, and then measure and embed the samples at normal
 * priority on the shared I/O and Default threads: with four lanes on the charger, a 4,644-song
 * sweep competed for hours with drawing, and filled the Default pool the app's own work (cover
 * colours, search, list mapping) waits on.
 *
 * TensorFlow Lite's worker threads are started from the thread that builds the interpreter, and
 * take its priority, so interpreters built here stay in the background too.
 *
 * One more thread than the most lanes, for the playing track's shape ([PlayingTrackRelief]).
 * Idle threads end after a while, so nothing is kept once a run is over.
 */
internal object AnalysisThreads {

    private const val THREADS = AnalysisLanes.MAX_LANES + 1
    private const val IDLE_SECONDS = 30L

    private val factory = object : ThreadFactory {
        private val count = AtomicInteger(0)

        override fun newThread(work: Runnable): Thread = Thread({
            Process.setThreadPriority(Process.THREAD_PRIORITY_BACKGROUND)
            work.run()
        }, "Analysis-${count.incrementAndGet()}")
    }

    val dispatcher: CoroutineDispatcher = ThreadPoolExecutor(
        THREADS,
        THREADS,
        IDLE_SECONDS,
        TimeUnit.SECONDS,
        LinkedBlockingQueue(),
        factory
    ).apply { allowCoreThreadTimeOut(true) }.asCoroutineDispatcher()
}
