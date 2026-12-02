package com.wander.android.ui.screens.library

import android.text.format.DateUtils
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import com.wander.android.R
import com.wander.android.data.model.LibrarySort
import com.wander.android.data.model.UnifiedTrack

/**
 * Why [track] stands where it does in a list in [sort]: how often it was played, or when it was
 * last heard. Null in an order that has no such reason, and for a track never played.
 */
@Composable
internal fun trackReason(track: UnifiedTrack, sort: LibrarySort?): String? = when (sort) {
    LibrarySort.MOST_PLAYED -> playsReason(track.playCount)
    LibrarySort.RECENTLY_PLAYED -> track.lastPlayedTimestamp?.let(::lastHeard)
    else -> null
}

/** "38 plays", or null for none: a count of nothing is no reason to stand anywhere. */
@Composable
internal fun playsReason(plays: Int): String? =
    plays.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.library_reason_plays, it, it) }

/** "Yesterday", "3 days ago": the day it was last heard, in the system's own words. */
private fun lastHeard(at: Long): String =
    DateUtils.getRelativeTimeSpanString(at, System.currentTimeMillis(), DateUtils.DAY_IN_MILLIS).toString()
