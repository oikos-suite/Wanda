package com.wander.android.core.audio.fingerprint

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.wander.android.core.notification.WorkProgressNotification
import com.wander.android.core.work.WorkControls

/**
 * The three ways the library measurement gets asked for.
 *
 * Split from [FingerprintIndexWorker] itself because they are a different concern and a different
 * audience: the worker is what runs, this is what every caller in the app touches, and keeping the
 * two in one file put the scheduling policy — constraints, uniqueness, tags — behind three hundred
 * lines about decoding.
 */
object FingerprintIndexing {

    internal const val NAME = "fingerprint-index"

    /** Names a single track to measure, instead of sweeping the library. */
    internal const val KEY_TRACK_ID = "track_id"

    /** The network rule a sweep was scheduled under, so its continuation keeps it. */
    internal const val KEY_ALLOW_MOBILE_DATA = "allow_mobile_data"

    /** Set on a sweep the user started from Settings. See [enqueueNow]. */
    internal const val KEY_EXPLICIT = "explicit"

    /**
     * Set on the batches a sweep queues after its first, so they carry on its count and its
     * pace instead of starting a new one. See `FingerprintPace`.
     */
    internal const val KEY_CONTINUATION = "continuation"

    /**
     * Set on a request that waited for the allowed network, so the run trusts WorkManager's word
     * that it is there instead of reading it again and waiting a second time. See [awaitNetwork].
     */
    internal const val KEY_AWAITED_NETWORK = "awaited_network"

    /** Marks the hourly charger pass, which only makes sure a sweep is queued. See [schedulePeriodic]. */
    internal const val KEY_PERIODIC = "periodic"

    /** How often the charger-only pass may run. */
    private const val PERIODIC_HOURS = 1L

    /**
     * Asks for the index to be brought up to date.
     *
     * `KEEP`, so repeated calls — every launch, say — join the run already queued instead of
     * cancelling and restarting it, which on a large library would mean never finishing.
     */
    fun enqueue(context: Context, allowMobileData: Boolean = false) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NAME,
            ExistingWorkPolicy.KEEP,
            sweepRequest(allowMobileData, explicit = false, continuation = false)
        )
    }

    /**
     * Queues the next batch of a sweep that stopped with work still left.
     *
     * Called by the worker itself, and the reason it no longer returns `Result.retry()`: a retry
     * is WorkManager's failure path, so every batch waited an exponential backoff — 30 s, a minute,
     * two … capped at five hours — and the attempt count never reset while the sweep was going. A
     * library of a few thousand tracks spent hours waiting per hundred tracks measured. And while
     * that delayed retry sat `ENQUEUED`, every [enqueue] (each track change) joined it under `KEEP`,
     * so nothing could hurry it along.
     *
     * `APPEND_OR_REPLACE` because the caller is usually the work running under [NAME]: `KEEP` would
     * see it and drop this request, `REPLACE` would cancel the batch doing the enqueueing.
     * Appending runs it as soon as the current batch succeeds.
     */
    internal fun enqueueContinuation(context: Context, allowMobileData: Boolean, explicit: Boolean) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NAME,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            sweepRequest(allowMobileData, explicit, continuation = true)
        )
    }

    /**
     * Hands the tracks that have to be fetched to a run that starts once the allowed network is
     * up, after a run measured what was already on the device. A single [trackId] keeps its own
     * name; a sweep continues under [NAME]. `APPEND_OR_REPLACE` for the reason
     * [enqueueContinuation] gives: the caller is the work running under that name.
     */
    internal fun awaitNetwork(context: Context, allowMobileData: Boolean, trackId: String?) {
        val name = if (trackId == null) NAME else "$NAME:$trackId"
        val request = if (trackId == null) {
            sweepRequest(allowMobileData, explicit = false, continuation = true, awaitNetwork = true)
        } else {
            trackRequest(trackId, allowMobileData, awaitNetwork = true)
        }
        WorkManager.getInstance(context).enqueueUniqueWork(name, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
    }

    /**
     * One batch of the library sweep.
     *
     * An [explicit] sweep — the user pressed "measure now" — sets no constraints, so its later
     * batches do not stall behind a charger or a Wi-Fi network the user already chose to go
     * without.
     *
     * No network rule either unless [awaitNetwork]: local files and downloads need none, so the
     * run starts at once and measures those, and hands the rest to [awaitNetwork] if the network
     * the user allows is missing.
     */
    private fun sweepRequest(
        allowMobileData: Boolean,
        explicit: Boolean,
        continuation: Boolean,
        awaitNetwork: Boolean = false
    ): OneTimeWorkRequest {
        val builder = OneTimeWorkRequestBuilder<FingerprintIndexWorker>()
            .addTag(WorkControls.tagFor(WorkProgressNotification.Kind.FINGERPRINT))
            .setInputData(
                workDataOf(
                    KEY_ALLOW_MOBILE_DATA to allowMobileData,
                    KEY_EXPLICIT to explicit,
                    KEY_CONTINUATION to continuation,
                    KEY_AWAITED_NETWORK to awaitNetwork
                )
            )
        if (explicit) return builder.build()
        return builder.setConstraints(constraints(allowMobileData, awaitNetwork)).build()
    }

    /** Not on a low battery, and on the allowed network only when [awaitNetwork] asks for it. */
    private fun constraints(allowMobileData: Boolean, awaitNetwork: Boolean): Constraints =
        Constraints.Builder()
            // Charging is **not** required, and that is a deliberate reversal.
            //
            // It reads like the cautious choice and it quietly gutted the feature.
            // A library that lives on Navidrome and YouTube Music is only reachable
            // while the app is in use, and "in use" and "plugged in" are close to
            // disjoint — so the index never filled, and a recogniser with an empty
            // index is not a conservative recogniser, it is a broken one.
            //
            // The cost was overstated. The decode is `MediaCodec`, which is the
            // same hardware path that plays the song, on one track at a time,
            // bounded per run with the rest deferred to the next.
            // What is actually expensive here is the network, and that is only waited
            // for by the tracks that have to be fetched; see [awaitNetwork].
            .setRequiresBatteryNotLow(true)
            .apply {
                if (awaitNetwork) {
                    setRequiredNetworkType(
                        if (allowMobileData) NetworkType.CONNECTED else NetworkType.UNMETERED
                    )
                }
            }
            .build()

    /**
     * Periodic background pass: runs when charging, on any network or none; the sweep it queues
     * measures what is on the device and leaves the rest for the allowed network.
     *
     * Hourly, so a phone put on the charger starts measuring within the hour, with every lane the
     * charger allows (see [AnalysisLanes]); at six hours a night on the charger often saw a single
     * pass, or none. The pass itself measures nothing: it queues the sweep under [NAME] (joining
     * one already there), so the charger never runs a second sweep over the same tracks beside it.
     */
    fun schedulePeriodic(context: Context, allowMobileData: Boolean = false) {
        val request = androidx.work.PeriodicWorkRequestBuilder<FingerprintIndexWorker>(
            PERIODIC_HOURS,
            java.util.concurrent.TimeUnit.HOURS
        )
            .addTag(WorkControls.tagFor(WorkProgressNotification.Kind.FINGERPRINT))
            // Carried so a periodic pass that hands its remainder to [enqueueContinuation] hands
            // over the same network rule.
            .setInputData(workDataOf(KEY_ALLOW_MOBILE_DATA to allowMobileData, KEY_PERIODIC to true))
            .setConstraints(
                Constraints.Builder()
                    .setRequiresCharging(true)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "$NAME-periodic",
            androidx.work.ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    /**
     * Queues one track to measure: at once when it is on the device, else on Wi-Fi (or mobile
     * data if enabled), through [awaitNetwork].
     *
     * No charging requirement, for the same reason as [enqueue]: this is the track the user is
     * playing right now, and a phone that is playing music is rarely plugged in. One track is one
     * bounded decode, not a library sweep.
     */
    fun enqueueFor(context: Context, trackId: String, allowMobileData: Boolean = false) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            "$NAME:$trackId",
            ExistingWorkPolicy.KEEP,
            trackRequest(trackId, allowMobileData, awaitNetwork = false)
        )
    }

    private fun trackRequest(trackId: String, allowMobileData: Boolean, awaitNetwork: Boolean): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<FingerprintIndexWorker>()
            .addTag(WorkControls.tagFor(WorkProgressNotification.Kind.FINGERPRINT))
            .setConstraints(constraints(allowMobileData, awaitNetwork))
            .setInputData(
                workDataOf(
                    KEY_TRACK_ID to trackId,
                    KEY_ALLOW_MOBILE_DATA to allowMobileData,
                    KEY_AWAITED_NETWORK to awaitNetwork
                )
            )
            .build()

    /**
     * Runs it now, ignoring every constraint, for a user who asked from Settings.
     *
     * The KDoc used to say "constraints and all" beside a builder that sets none. Asking
     * explicitly is the one case where overriding them is right — the user is looking at the
     * screen and has said to go — so the behaviour stays and the description is corrected.
     */
    fun enqueueNow(context: Context) {
        WorkManager.getInstance(context).enqueueUniqueWork(
            NAME,
            ExistingWorkPolicy.REPLACE,
            // Mobile data allowed: with no constraints the first batch already runs on whatever
            // network there is, and its continuations must not quietly change that.
            sweepRequest(allowMobileData = true, explicit = true, continuation = false)
        )
    }
}
