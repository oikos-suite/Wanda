package com.wander.android.data.model

import androidx.compose.runtime.Immutable

/**
 * A radio that starts from the sound of one track and arrives at the sound of another, through the
 * library's tracks that sit between them. Made by dropping one cover onto another on Home.
 */
@Immutable
sealed interface BridgeRadio {

    /** [stops] between [from] and [to], in play order; the two ends are not among them. */
    @Immutable
    data class Ready(val from: UnifiedTrack, val to: UnifiedTrack, val stops: List<BridgeStop>) : BridgeRadio {
        /** Everything the bridge plays, ends included. */
        val tracks: List<UnifiedTrack> get() = listOf(from) + stops.map { it.track } + to
    }

    /**
     * [track] has not been through the audio analysis yet, so there is no sound to start or end
     * from. Not answered with a guess: the bridge is only worth playing if it follows the audio.
     */
    @Immutable
    data class NotAnalysed(val track: UnifiedTrack) : BridgeRadio

    /** Both ends were analysed, but no other track in the library has been. */
    @Immutable
    data object NothingBetween : BridgeRadio
}

/** A track on a bridge, and how far along it sounds, from 0 (like the first end) to 1 (the second). */
@Immutable
data class BridgeStop(val track: UnifiedTrack, val along: Float)
