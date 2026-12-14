package com.wander.android.ui.screens.library

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A section of the Library to land on, and the one chip to show it through, if any. */
data class LibraryJump(val tab: LibraryTab, val filter: LibraryFilter? = null)

/**
 * Holds the one [LibraryJump] asked for from outside the Library — a long press on the dock's
 * Library button — until the Library carries it out. A StateFlow, like `ShellRequests`, so a jump
 * asked before the Library has composed is still waiting when it does.
 */
@Singleton
class LibraryJumps @Inject constructor() {
    private val _pending = MutableStateFlow<LibraryJump?>(null)
    val pending: StateFlow<LibraryJump?> = _pending.asStateFlow()

    fun request(jump: LibraryJump) {
        _pending.value = jump
    }

    /** Clears [jump] if it is still the pending one. */
    fun consume(jump: LibraryJump) {
        _pending.compareAndSet(jump, null)
    }
}
