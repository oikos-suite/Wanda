package com.wander.android.ui.screens.social

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.wander.android.R

/** Following what the linked peer plays, with no server in between. */
internal class OffGridListenAlong(
    val isFollowing: Boolean,
    val nowPlaying: String?,
    val unresolvable: String?,
    val onStart: () -> Unit,
    val onStop: () -> Unit
) {
    @Composable
    fun line(): String? = when {
        unresolvable != null -> stringResource(R.string.offgrid_cant_find, unresolvable)
        nowPlaying != null -> nowPlaying
        isFollowing -> stringResource(R.string.offgrid_waiting)
        else -> null
    }
}
