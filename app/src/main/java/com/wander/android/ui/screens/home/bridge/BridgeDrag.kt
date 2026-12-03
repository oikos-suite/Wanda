package com.wander.android.ui.screens.home.bridge

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.wander.android.data.model.UnifiedTrack

/**
 * A cover being carried across Home to another track's, to make a bridge radio between the two.
 *
 * Every track that can be either end registers how to find where it sits on screen ([place]), keyed
 * by an identity of its own rather than by track, since one track can sit on two shelves. Where it
 * sits is asked only while a cover is carried: working it out for every cover on every frame of a
 * scroll, in case one is picked up, was most of what a scroll of Home cost. [lift] picks
 * one up, [moveTo] follows the finger and finds what it is over, [drop] sends the cover flying to
 * that track (or home again), and [landed], once it gets there, opens the bridge if it landed on
 * another track. All positions are in root coordinates.
 */
@Stable
internal class BridgeDrag(
    private val onLift: () -> Unit,
    private val onBridge: (from: UnifiedTrack, to: UnifiedTrack) -> Unit
) {
    private val places = HashMap<Any, BridgePlace>()

    /** The track in hand, from the lift until its cover lands. */
    var source by mutableStateOf<UnifiedTrack?>(null)
        private set
    var sourceKey by mutableStateOf<Any?>(null)
        private set

    /** The track the cover is over, which letting go would bridge to. */
    var target by mutableStateOf<UnifiedTrack?>(null)
        private set
    var targetKey by mutableStateOf<Any?>(null)
        private set

    /** Where the finger is. */
    var pointer by mutableStateOf(Offset.Zero)
        private set

    /** Where the let-go cover is flying to, or null while it is still held. */
    var landing by mutableStateOf<Offset?>(null)
        private set

    /** The track a screen reader user chose to start a bridge from, waiting for the other end. */
    var armed by mutableStateOf<UnifiedTrack?>(null)
        private set

    fun place(key: Any, track: UnifiedTrack, bounds: () -> Rect?) {
        places[key] = BridgePlace(track, bounds)
    }

    fun forget(key: Any) {
        places.remove(key)
    }

    fun lift(key: Any, at: Offset) {
        val place = places[key] ?: return
        sourceKey = key
        source = place.track
        pointer = at
        landing = null
        onLift()
    }

    fun moveTo(at: Offset) {
        pointer = at
        val over = places.entries.firstOrNull { (key, place) ->
            key !== sourceKey && place.track.id != source?.id && place.bounds()?.contains(at) == true
        }
        targetKey = over?.key
        target = over?.value?.track
    }

    fun drop() {
        landing = (targetKey ?: sourceKey)?.let(places::get)?.bounds()?.center ?: pointer
    }

    fun landed() {
        val from = source
        val to = target
        source = null
        sourceKey = null
        target = null
        targetKey = null
        landing = null
        if (from != null && to != null) onBridge(from, to)
    }

    /** The gesture was taken away before it was let go: nothing is bridged. */
    fun cancel() {
        if (sourceKey == null || landing != null) return
        target = null
        targetKey = null
        landed()
    }

    fun arm(track: UnifiedTrack) {
        armed = track
    }

    fun bridgeTo(track: UnifiedTrack) {
        val from = armed ?: return
        armed = null
        onBridge(from, track)
    }
}

/** One track that can end a bridge, and where it sits on screen now; null once it has left it. */
internal class BridgePlace(val track: UnifiedTrack, val bounds: () -> Rect?)

/** Home's bridge drag, for its tracks to join in; null everywhere else, where they do not. */
internal val LocalBridgeDrag = staticCompositionLocalOf<BridgeDrag?> { null }
