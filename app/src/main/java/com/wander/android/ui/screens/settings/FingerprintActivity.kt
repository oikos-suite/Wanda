package com.wander.android.ui.screens.settings

import com.wander.android.core.audio.fingerprint.AnalysisBlocker

/** What the analysis is doing right now: the one line the Fingerprints screen always shows. */
internal enum class FingerprintActivity {
    /** The person paused it. */
    PAUSED,

    /** The recognition model is not downloaded yet, so nothing can be fingerprinted. */
    NO_MODEL,

    /** One song or more is being measured this moment. */
    MEASURING,

    /** Songs are left, and the run waits for Wi-Fi (or any network, with mobile data allowed). */
    WAITING_NETWORK,

    /** Songs are left, and the run waits for the battery to stop being low. */
    WAITING_BATTERY,

    /** Songs are left and nothing holds the run back: it is about to start, or between batches. */
    STARTING,

    /** Everything is measured but the songs that failed, which will be tried again. */
    RETRY_LATER,

    /** Every song is measured. */
    DONE;

    companion object {
        /**
         * The activity for a library with [remaining] songs still to measure and [failed] that
         * failed and wait for their retry. Pure, so the order of the rules can be tested.
         */
        fun of(
            paused: Boolean,
            modelReady: Boolean,
            measuring: Boolean,
            remaining: Int,
            failed: Int,
            blocker: AnalysisBlocker?
        ): FingerprintActivity = when {
            paused -> PAUSED
            !modelReady -> NO_MODEL
            measuring -> MEASURING
            remaining > 0 && blocker == AnalysisBlocker.NETWORK -> WAITING_NETWORK
            remaining > 0 && blocker == AnalysisBlocker.BATTERY -> WAITING_BATTERY
            remaining > 0 -> STARTING
            failed > 0 -> RETRY_LATER
            else -> DONE
        }
    }
}
