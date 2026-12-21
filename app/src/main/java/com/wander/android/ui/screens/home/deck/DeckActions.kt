package com.wander.android.ui.screens.home.deck

import androidx.compose.runtime.Stable
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.sources.agro.AgroHandoffState
import com.wander.android.data.sources.agro.FriendJam

/** Everything a card of the stack can do. */
@Stable
internal interface DeckActions {
    fun resume(session: AgroHandoffState)
    fun decline(session: AgroHandoffState)

    /** Plays a card's own songs from [index]. */
    fun play(card: HomeCard, tracks: List<UnifiedTrack>, index: Int)
    fun shuffle(card: HomeCard, tracks: List<UnifiedTrack>)
    fun showMenu(track: UnifiedTrack)
    fun join(jam: FriendJam)
    fun watchReplay(year: Int)
    fun hideReplay(year: Int)
}

/** What is under way that a card's button waits for. */
@Stable
internal class DeckBusy(val isResuming: Boolean, val isJoining: Boolean)
