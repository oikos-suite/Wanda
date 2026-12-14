package com.wander.android.core.audio.fingerprint

import android.content.Context
import androidx.work.Data

/**
 * What one [FingerprintIndexWorker] run was asked to do, read from the input data
 * [FingerprintIndexing] wrote, and the network rule that follows from it.
 */
internal class FingerprintRunInput(private val data: Data) {

    /** The one track to measure, or null for a library sweep. */
    val requestedId: String? get() = data.getString(FingerprintIndexing.KEY_TRACK_ID)

    val explicit: Boolean get() = data.getBoolean(FingerprintIndexing.KEY_EXPLICIT, false)

    val allowMobileData: Boolean get() = data.getBoolean(FingerprintIndexing.KEY_ALLOW_MOBILE_DATA, false)

    val continuation: Boolean get() = data.getBoolean(FingerprintIndexing.KEY_CONTINUATION, false)

    val periodic: Boolean get() = data.getBoolean(FingerprintIndexing.KEY_PERIODIC, false)

    /**
     * Whether this run may fetch tracks: always when asked from Settings, and after waiting for
     * the network, since WorkManager has just said it is there (reading it again could disagree,
     * and wait forever); otherwise when the network the user allows is up now.
     */
    fun networkReady(context: Context): Boolean =
        explicit ||
            data.getBoolean(FingerprintIndexing.KEY_AWAITED_NETWORK, false) ||
            AnalysisConditions.networkAllowed(context, allowMobileData)

    /** Leaves the tracks that have to be fetched to a run on the allowed network, when any were held. */
    fun awaitNetworkIf(context: Context, held: Boolean) {
        if (held) FingerprintIndexing.awaitNetwork(context, allowMobileData, requestedId)
    }
}
