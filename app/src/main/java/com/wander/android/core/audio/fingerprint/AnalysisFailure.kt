package com.wander.android.core.audio.fingerprint

/**
 * Why the analysis could not finish a track, stored on the track (`tracks.lastFailure`) so the
 * Fingerprints screen can say it in words instead of a bare count of failures.
 *
 * Kept by name in Room: [fromStored] reads an unknown or missing name as [ERROR], so renaming a
 * value never breaks a row written by an older build, it only blurs its reason once.
 */
enum class AnalysisFailure {
    /** No stream could be had for it: the server was offline, a session expired, the item is gone. */
    UNREACHABLE,

    /** The audio came, but this phone could not decode it, or the download was cut short. */
    UNREADABLE,

    /** Decoded, but too short or too quiet to measure in full. */
    INCOMPLETE,

    /** Something unexpected went wrong while measuring it. */
    ERROR;

    companion object {
        fun fromStored(name: String?): AnalysisFailure = entries.firstOrNull { it.name == name } ?: ERROR
    }
}
