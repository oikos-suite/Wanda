package com.wander.android.data.model

import androidx.compose.runtime.Immutable

/**
 * A track's shape for the player: how loud it is along its length, [levels] from 0 (quiet) to 1
 * (its loudest), evenly spread over its first [coveredMs], and where its refrains are, if its
 * synced lyrics show any. No lyrics, or none that repeat, is an empty [refrains], not a guess.
 */
@Immutable
data class TrackRelief(val levels: List<Float>, val coveredMs: Long, val refrains: List<Refrain>)

/** One time a refrain is sung, in song time. */
@Immutable
data class Refrain(val startMs: Long, val endMs: Long)
