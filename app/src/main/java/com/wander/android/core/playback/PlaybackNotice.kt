package com.wander.android.core.playback

import com.wander.android.core.text.UiText

/**
 * A notice for the snackbar: its [message] and, when what it reports can be taken back, the
 * [undo] that does so, offered as the snackbar's action.
 */
data class PlaybackNotice(val message: UiText, val undo: (() -> Unit)? = null)
