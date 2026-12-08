package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.BackdropBlurController
import com.wander.android.ui.components.GestureShotTracks
import com.wander.android.ui.components.LocalBackdropBlur
import com.wander.android.ui.components.LocalTrackMenuAnchor
import com.wander.android.ui.components.ShotCallbacks
import com.wander.android.ui.components.TrackActionSheetFlow
import com.wander.android.ui.components.TrackActionState
import com.wander.android.ui.components.TrackMenu
import com.wander.android.ui.components.TrackMenuAnchor
import com.wander.android.ui.components.TrackMenuLift
import com.wander.android.ui.components.TrackMenuSheetBody
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.WandaSheet
import com.wander.android.ui.components.backdropBlur
import com.wander.android.ui.components.buildTrackMenu
import com.wander.android.ui.components.menuKey
import com.wander.android.ui.components.rememberMenuOpening
import com.wander.android.ui.components.selection.RowSwipeActions
import com.wander.android.ui.components.selection.TrackSwipeSteps
import com.wander.android.ui.components.trackMenuText
import com.wander.android.ui.screens.home.bridge.BridgeDrag
import com.wander.android.ui.screens.home.bridge.BridgeDragLayer
import com.wander.android.ui.screens.home.bridge.LocalBridgeDrag
import com.wander.android.ui.screens.home.bridge.bridgeEnd
import com.wander.android.ui.screens.social.JamUiState
import com.wander.android.ui.theme.WanderTheme

/**
 * Home as a long press meets it: the lead shelf's pager of rows, a carousel of cards, a list of
 * swiping rows and a grid of large cards, all with the bridge ends Home gives them, and the menu
 * the long press opens — the arc over a row, the sheet over a card — as `TrackActionsSheet` opens
 * it. [places] gets where each kind sits, by [HomeHoldPlace], to aim the finger at.
 */
@Composable
internal fun HomeHoldShotPage(
    held: MutableState<UnifiedTrack?>,
    places: MutableMap<HomeHoldPlace, Rect>,
    anchor: TrackMenuAnchor,
    /** The first item shown, so a shelf further down can be filmed on screen. */
    startAt: Int = 0
) {
    WanderTheme(dynamicColor = false, darkTheme = true) {
        val blur = remember { BackdropBlurController() }
        val drag = remember { BridgeDrag(onLift = { held.value = null }, onBridge = { _, _ -> }) }
        val open: (UnifiedTrack) -> Unit = { held.value = it }
        CompositionLocalProvider(
            LocalTrackMenuAnchor provides anchor,
            LocalBackdropBlur provides blur,
            LocalBridgeDrag provides drag
        ) {
            Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize().backdropBlur(enabled = true) { blur.amount() }) {
                    HomeHoldShelves(places, open, rememberLazyListState(initialFirstVisibleItemIndex = startAt))
                    BridgeDragLayer(drag)
                }
                held.value?.let { track -> HomeHoldMenu(track) { held.value = null } }
            }
        }
    }
}

/** What the finger is aimed at on [HomeHoldShotPage]. */
internal enum class HomeHoldPlace { PAGER_ROW, CARD, LIST_ROW, LARGE_CARD }

@Composable
private fun HomeHoldShelves(
    places: MutableMap<HomeHoldPlace, Rect>,
    open: (UnifiedTrack) -> Unit,
    list: LazyListState
) {
    val tracks = GestureShotTracks
    val at: (HomeHoldPlace) -> Modifier = { place ->
        Modifier.onGloballyPositioned { places[place] = it.boundsInWindow() }
    }
    LazyColumn(
        state = list,
        contentPadding = PaddingValues(top = 48.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Column {
                SectionTitle("Quick picks")
                TrackPagerShelf(
                    tracks = tracks,
                    pagerState = rememberPagerState { pageCountFor(tracks.size) },
                    onPlay = {},
                    onLongPress = open,
                    modifier = at(HomeHoldPlace.PAGER_ROW)
                )
            }
        }
        item { CardShelf(tracks, open, marked = at(HomeHoldPlace.CARD)) }
        item { SectionTitle("For tonight") }
        items(tracks.take(LIST_ROWS)) { track ->
            ListRow(track, open, if (track == tracks[2]) at(HomeHoldPlace.LIST_ROW) else Modifier)
        }
        item {
            Column {
                SectionTitle("Rediscover")
                LargeCardShelf(
                    tracks = tracks,
                    sectionId = "large",
                    gridState = remember { LazyGridState() },
                    onPlay = {},
                    onLongPress = open,
                    modifier = at(HomeHoldPlace.LARGE_CARD)
                )
            }
        }
    }
}

/** A carousel of cards, as Home's track carousel lays it out; the second card is [marked]. */
@Composable
private fun CardShelf(tracks: List<UnifiedTrack>, open: (UnifiedTrack) -> Unit, marked: Modifier) {
    Column {
        SectionTitle("Heavy rotation")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(horizontal = 20.dp)
        ) {
            items(tracks) { track ->
                HorizontalTrackCard(
                    track = track,
                    index = 0,
                    onPlay = {},
                    onLongPress = { open(track) },
                    modifier = Modifier
                        .bridgeEnd(track, MaterialTheme.shapes.medium)
                        .then(if (track == tracks[1]) marked else Modifier)
                )
            }
        }
    }
}

/** One of Home's swiping rows, as its track list lays it out. */
@Composable
private fun ListRow(track: UnifiedTrack, open: (UnifiedTrack) -> Unit, modifier: Modifier) {
    TrackSwipeSteps(
        track = track,
        liked = false,
        enabled = true,
        actions = RowSwipeActions(playNext = {}, queue = {}, like = { _, _ -> }, playlist = {}),
        modifier = modifier
    ) {
        TrackRow(
            track = track,
            onPlay = {},
            onLongPress = { open(track) },
            modifier = Modifier.bridgeEnd(track, MaterialTheme.shapes.medium)
        )
    }
}

/** The menu as `TrackActionsSheet` opens it: the arc over a lifted row, else the sheet at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeHoldMenu(track: UnifiedTrack, onClosed: () -> Unit) {
    val opening = rememberMenuOpening(track.menuKey)
    val text = trackMenuText(removeLabel = null)
    val menuFor: (() -> Unit) -> TrackMenu = { dismiss ->
        buildTrackMenu(
            track = track,
            state = TrackActionState(
                playable = true,
                hasDropFriends = false,
                jamState = JamUiState(),
                rowSwipes = opening.pressed?.swipes == true
            ),
            text = text,
            callbacks = ShotCallbacks,
            suggestToJam = {},
            sheet = TrackActionSheetFlow(onPickFriend = {}, onChooseShare = {}, animatedDismiss = dismiss)
        )
    }
    val pressed = opening.pressed
    if (opening.arc && pressed != null) {
        TrackMenuLift(
            row = pressed,
            liked = false,
            onToggleLike = {},
            menu = menuFor,
            onMore = opening::more,
            onClosed = { opening.arcClosed(onClosed) }
        )
    }
    if (!opening.sheet) return
    WandaSheet(
        onDismissRequest = onClosed,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) { dismiss ->
        TrackMenuSheetBody(menu = menuFor(dismiss), track = track, liked = false, onToggleLike = {})
    }
}

private const val LIST_ROWS = 4
