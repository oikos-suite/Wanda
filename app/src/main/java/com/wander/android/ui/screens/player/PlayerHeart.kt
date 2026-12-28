package com.wander.android.ui.screens.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.LikeButton

/** The heart of the playing [track]: a new one for each, so that a liked song arriving is no like. */
@Composable
internal fun PlayerHeart(
    track: UnifiedTrack,
    isLiked: Boolean,
    onToggle: (UnifiedTrack) -> Unit,
    size: Dp,
    modifier: Modifier = Modifier
) = key(track.id) { LikeButton(isLiked, onToggle = { onToggle(track) }, modifier = modifier, size = size) }
