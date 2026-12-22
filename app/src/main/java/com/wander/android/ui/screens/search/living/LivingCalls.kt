package com.wander.android.ui.screens.search.living

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wander.android.data.model.InstantMatch
import com.wander.android.data.model.UnifiedTrack

/** What a match on stage does. */
internal class LivingCalls(
    val onOpen: (InstantMatch) -> Unit,
    val onPlay: (InstantMatch) -> Unit,
    val onMore: (InstantMatch) -> Unit,
    /** Whether a song is among those selected, null while none are. */
    val isSelected: (InstantMatch) -> Boolean?,
    /** Wraps a song in its swipe steps, which only a row answers to. */
    val swipe: @Composable (track: UnifiedTrack, isRow: Boolean, Modifier, content: @Composable () -> Unit) -> Unit
)
