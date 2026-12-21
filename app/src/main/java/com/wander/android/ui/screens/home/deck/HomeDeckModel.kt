package com.wander.android.ui.screens.home.deck

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.sources.agro.AgroHandoffState
import com.wander.android.data.sources.agro.FriendJam
import com.wander.android.ui.LocalDockCover
import com.wander.android.ui.agro.AgroSessionViewModel
import com.wander.android.ui.screens.home.HomeUiState
import com.wander.android.ui.screens.home.HomeViewModel
import com.wander.android.ui.screens.home.SectionOnRepeat

/** Home's stack as one thing: the cards it should hold, where they are, and what they do. */
@Stable
internal class HomeDeckModel(
    val cards: List<HomeCard>,
    val deck: DeckState,
    val mover: DeckMover,
    val actions: DeckActions,
    val busy: DeckBusy,
    val isShown: Boolean
) {
    /** The shelf a card stands for, which the page then doesn't show again further down. */
    val leadShelf: String? = if (isShown && cards.any { it is HomeCard.Picks }) SectionOnRepeat else null
    val hasResume: Boolean = isShown && cards.any { it is HomeCard.Resume }
}

/** The pages a card leads out to. */
internal class DeckExits(val onOpenJam: () -> Unit, val onOpenReplay: (year: Int) -> Unit)

@Composable
internal fun rememberHomeDeck(
    state: HomeUiState,
    home: HomeViewModel,
    agro: AgroSessionViewModel,
    deckViewModel: HomeDeckViewModel,
    exits: DeckExits,
    onShowMenu: (UnifiedTrack) -> Unit
): HomeDeckModel {
    val found by deckViewModel.cards.collectAsStateWithLifecycle()
    val isResuming by agro.isResuming.collectAsStateWithLifecycle()
    val isJoining by deckViewModel.isJoining.collectAsStateWithLifecycle()
    LifecycleStartEffect(deckViewModel) {
        deckViewModel.refresh()
        onStopOrDispose {}
    }

    val cards = remember(found, state.sections, state.selectedSource) { homeCards(found, state) }
    val deck = rememberDeckState()
    val mover = rememberDeckMover(deck)
    val leave by rememberUpdatedState(exits)
    val menu by rememberUpdatedState(onShowMenu)
    val actions = remember(home, agro, deckViewModel) {
        object : DeckActions {
            override fun resume(session: AgroHandoffState) = agro.resume(session)
            override fun decline(session: AgroHandoffState) = deckViewModel.decline(session)
            override fun play(card: HomeCard, tracks: List<UnifiedTrack>, index: Int) {
                if (card is HomeCard.Picks) home.shelfUsage.record(SectionOnRepeat)
                deckViewModel.play(tracks, index)
            }
            override fun shuffle(card: HomeCard, tracks: List<UnifiedTrack>) = play(card, tracks.shuffled(), 0)
            override fun showMenu(track: UnifiedTrack) = menu(track)
            override fun join(jam: FriendJam) = deckViewModel.join(jam) { leave.onOpenJam() }
            override fun watchReplay(year: Int) = leave.onOpenReplay(year)
            override fun hideReplay(year: Int) = deckViewModel.hideReplay(year)
        }
    }
    val busy = remember(isResuming, isJoining) { DeckBusy(isResuming, isJoining) }

    val openReplay = deck.cards.firstOrNull { it.key == deck.openKey } as? HomeCard.Replay
    LaunchedEffect(openReplay?.year) { openReplay?.let { deckViewModel.loadReplay(it.year) } }

    // The dock would lie over the foot of an open page.
    val coverDock = LocalDockCover.current
    val isPageUp = deck.isPageUp
    DisposableEffect(coverDock, isPageUp) {
        coverDock(isPageUp)
        onDispose { coverDock(false) }
    }

    val isShown = cards.isNotEmpty() && !state.isLoading && !state.isEmpty && !state.editing
    return remember(cards, deck, mover, actions, busy, isShown) {
        HomeDeckModel(cards, deck, mover, actions, busy, isShown)
    }
}

/**
 * The stack's cards in order: a session to pick up first, then Home's lead shelf while it still
 * leads, then the rest. The source filter reaches the one card that comes from a single source.
 */
internal fun homeCards(found: List<HomeCard>, state: HomeUiState): List<HomeCard> {
    val picks = state.sections.firstOrNull()
        ?.takeIf { it.id == SectionOnRepeat && it.tracks.isNotEmpty() }
        ?.let { HomeCard.Picks(it.title, it.tracks) }
    val source = state.selectedSource
    val (resume, others) = found
        .filter { it !is HomeCard.NewAlbum || source == null || it.album.source == source }
        .partition { it is HomeCard.Resume }
    return resume + listOfNotNull(picks) + others
}
