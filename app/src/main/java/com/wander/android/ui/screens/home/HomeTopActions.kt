package com.wander.android.ui.screens.home

import com.wander.android.data.model.SourceType

/** Whose music Home shows, and what the buttons at its top open. */
internal class HomeTopActions(
    val sources: List<SourceType>,
    val source: SourceType?,
    val onSource: (SourceType?) -> Unit,
    val onCustomize: () -> Unit,
    /** Another device's session, when there is one to take over from. */
    val onOpenSessions: (() -> Unit)?,
    val onOpenSettings: () -> Unit
)
