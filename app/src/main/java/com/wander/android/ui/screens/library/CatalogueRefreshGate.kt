package com.wander.android.ui.screens.library

import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * How often visiting the library rescans the device and re-reads every source's albums on its own.
 *
 * Coming back to the library is not news for either, and on a large library both are slow. Held
 * for the process, so leaving and coming back does not reset it. A pull always goes through.
 */
internal object CatalogueRefreshGate {
    private const val INTERVAL_MS = 5 * 60 * 1000L

    @Volatile
    private var last = 0L

    private val _reopened = MutableStateFlow(0)

    /** Counts [reopen]s, so a library already open refreshes at once instead of on its next visit. */
    val reopened: StateFlow<Int> = _reopened.asStateFlow()

    @Synchronized
    fun due(): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (last != 0L && now - last < INTERVAL_MS) return false
        last = now
        return true
    }

    /**
     * After a backup is restored. It carries no albums and none of the servers' playlists, and may
     * have brought sign-ins, so what was fetched before it says nothing about what is there now.
     */
    @Synchronized
    fun reopen() {
        last = 0L
        _reopened.update { it + 1 }
    }
}
