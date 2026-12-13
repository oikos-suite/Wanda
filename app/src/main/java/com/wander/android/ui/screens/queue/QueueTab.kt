package com.wander.android.ui.screens.queue

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.History
import androidx.compose.ui.graphics.vector.ImageVector
import com.wander.android.R

/** The two halves of the local queue the drawer can show. */
internal enum class QueueTab(@StringRes val label: Int, val icon: ImageVector) {
    UP_NEXT(R.string.queue_section_up_next, Icons.AutoMirrored.Rounded.QueueMusic),
    HISTORY(R.string.queue_next_tab_history, Icons.Rounded.History)
}
