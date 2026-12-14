package com.wander.android.core.audio.fingerprint

import com.wander.android.core.notification.WorkEta
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * How far a library sweep has got and how fast it goes, across all of its batches.
 *
 * A sweep runs as a chain of short runs (see [FingerprintIndexWorker]), and each run used to count
 * and time itself alone: the bar went from 0 to the batch's hundred and back to 0 every few minutes
 * without ever reaching the end, and the time left was the batch's — half an hour on a library that
 * needed a night. Here the count runs from the first batch of the sweep to the last, and the pace
 * is the time spent measuring over the songs measured, so the estimate covers every song left.
 *
 * Only the time spent inside runs counts. The wait between two batches can be minutes on the
 * charger and hours while the run waits for Wi-Fi, and it says nothing about how long a song takes.
 *
 * The pace starts again when the number of lanes changes: on the charger four songs go at once,
 * and an average taken over one lane would hold the estimate at four times the truth for the rest
 * of the night. In memory only, like [FingerprintProgress]: if the process dies between batches the
 * next one starts a fresh count, which is a shorter bar, not a wrong one.
 */
@Singleton
class FingerprintPace @Inject constructor() {

    /** Where the sweep is: [measured] of [total] songs, and the time left when it can be said. */
    data class Progress(val measured: Int, val total: Int, val left: WorkEta.Estimate?)

    private var lanes = 0
    private var spentMs = 0L
    private var counted = 0
    private var runStartMs = 0L
    private var runDone = 0
    private var remaining = 0
    private var measured = 0

    private val _left = MutableStateFlow<WorkEta.Estimate?>(null)

    /** The time left while a run is going, for the Fingerprints screen; null between runs. */
    val left: StateFlow<WorkEta.Estimate?> = _left.asStateFlow()

    /**
     * A run of [lanes] begins with [remaining] songs left. [newSweep] is false for the batches a
     * sweep queues after its first, which carry on its count; a new sweep counts from zero.
     */
    @Synchronized
    fun runStarted(lanes: Int, remaining: Int, newSweep: Boolean, nowMs: Long): Progress {
        if (newSweep) measured = 0
        if (newSweep || lanes != this.lanes) {
            spentMs = 0L
            counted = 0
        }
        this.lanes = lanes
        this.remaining = remaining
        runStartMs = nowMs
        runDone = 0
        return progress(nowMs)
    }

    /** One song is through, measured or failed: either way it is no longer left. */
    @Synchronized
    fun trackDone(nowMs: Long): Progress {
        runDone++
        measured++
        remaining = (remaining - 1).coerceAtLeast(0)
        return progress(nowMs)
    }

    /** The run is over: its time joins the pace, and the screen stops showing a time left. */
    @Synchronized
    fun runEnded(nowMs: Long) {
        spentMs += (nowMs - runStartMs).coerceAtLeast(0L)
        counted += runDone
        runDone = 0
        _left.value = null
    }

    private fun progress(nowMs: Long): Progress {
        val done = counted + runDone
        // A clock started early by the time earlier runs spent: elapsed is then all measuring time.
        val left = WorkEta(runStartMs - spentMs).estimate(done, done + remaining, nowMs)
        _left.value = left
        return Progress(measured, measured + remaining, left)
    }
}
