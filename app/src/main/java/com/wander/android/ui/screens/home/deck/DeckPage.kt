package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction

/**
 * What an open card shows under its picture: a sheet that rises over the picture's foot, with the
 * card's own words on it (drawn by the card, [wordsHeight] tall), its two buttons, and its songs.
 */
@Composable
internal fun DeckPage(
    card: HomeCard,
    geometry: DeckGeometry,
    scroll: ScrollState,
    wordsHeight: Int,
    opening: () -> Float,
    actions: DeckActions,
    busy: DeckBusy,
    insets: PaddingValues,
    pull: NestedScrollConnection
) {
    val overlap = SheetOverlap
    Column(Modifier.nestedScroll(pull).verticalScroll(scroll)) {
        Spacer(Modifier.height(geometry.heroHeight.dp - overlap))
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
            modifier = Modifier.fillMaxWidth().heightIn(min = geometry.height.dp - geometry.heroHeight.dp + overlap)
        ) {
            val words = with(LocalDensity.current) { wordsHeight.toDp() }
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = overlap - 16.dp + words + 20.dp,
                    bottom = insets.calculateBottomPadding() + 16.dp
                )
            ) {
                val pair = pageButtons(card, actions, busy)
                ConnectedGroup(
                    actions = pair,
                    size = ConnectedSize.ROW,
                    weights = listOf(MAIN_WEIGHT, 1f).take(pair.size),
                    text = { if (it.emphasis == ActionEmphasis.PRIMARY) it.label else "" },
                    modifier = Modifier.fillMaxWidth().risesWith(opening, 0)
                )
                DeckRows(card, opening, actions)
            }
        }
    }
}

/** The one thing the page is for, and beside it either another way to play it or a way out. */
@Composable
private fun pageButtons(card: HomeCard, actions: DeckActions, busy: DeckBusy): List<MenuAction> = when (card) {
    is HomeCard.Resume -> listOf(
        MenuAction(
            icon = Icons.Rounded.PlayArrow,
            label = stringResource(
                if (busy.isResuming) R.string.session_finding_here else R.string.session_continue_here
            ),
            emphasis = ActionEmphasis.PRIMARY,
            onClick = { actions.resume(card.session) }
        ),
        MenuAction(Icons.Rounded.Close, stringResource(R.string.common_not_now), ActionEmphasis.SECONDARY) {
            actions.decline(card.session)
        }
    )
    is HomeCard.Picks -> playPair(card, card.tracks, actions)
    is HomeCard.NewAlbum -> playPair(card, card.album.tracks, actions)
    is HomeCard.LiveJam -> listOf(
        MenuAction(Icons.Rounded.Group, stringResource(R.string.home_deck_jam_join), ActionEmphasis.PRIMARY) {
            actions.join(card.jam)
        }
    )
    is HomeCard.Replay -> listOf(
        MenuAction(Icons.Rounded.PlayArrow, stringResource(R.string.home_deck_replay_watch), ActionEmphasis.PRIMARY) {
            actions.watchReplay(card.year)
        },
        MenuAction(Icons.Rounded.VisibilityOff, stringResource(R.string.replay_offer_never), ActionEmphasis.SECONDARY) {
            actions.hideReplay(card.year)
        }
    )
}

@Composable
private fun playPair(
    card: HomeCard,
    tracks: List<UnifiedTrack>,
    actions: DeckActions
): List<MenuAction> = listOf(
    MenuAction(Icons.Rounded.PlayArrow, stringResource(R.string.home_deck_play), ActionEmphasis.PRIMARY) {
        actions.play(card, tracks, 0)
    },
    MenuAction(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), ActionEmphasis.SECONDARY) {
        actions.shuffle(card, tracks)
    }
)

private val SheetOverlap = 36.dp
private val SheetCorner = 36.dp
private const val MAIN_WEIGHT = 2.2f
