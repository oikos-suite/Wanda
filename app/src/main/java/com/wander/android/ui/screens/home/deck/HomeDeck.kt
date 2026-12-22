package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.glass
import com.wander.android.ui.components.glassEdgeColor
import com.wander.android.ui.components.glassSource
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.rememberPageGlass
import dev.chrisbanes.haze.HazeState
import kotlin.math.abs
import kotlinx.coroutines.launch

/**
 * Home's [list] with its stack of cards over it. The list leaves an empty item where the stack
 * rests; from there the cards follow its scrolling into a glass bar at the top, and any of them can
 * open over the whole page.
 *
 * [headerHeight] is the list's first item's, and [gap] the space the list puts between items: with
 * the scroll position they are all the stack needs to know where it belongs. [pinned] is the
 * header's buttons, which stay put above the bar.
 */
@Composable
internal fun HomeDeck(
    model: HomeDeckModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    headerHeight: Int,
    gap: Dp,
    pinned: @Composable (Modifier) -> Unit,
    list: @Composable () -> Unit
) {
    if (!model.isShown || headerHeight == 0) {
        Box(Modifier.fillMaxSize()) { list() }
        return
    }
    val deck = model.deck
    val density = LocalDensity.current
    val haptics = rememberHaptics()
    val start = contentPadding.calculateStartPadding(LocalLayoutDirection.current)
    val inset = contentPadding.calculateTopPadding()
    val headerRoom = with(density) { headerHeight.toDp() } + gap

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val geometry = remember(maxWidth, maxHeight, start, inset, headerRoom) {
            DeckGeometry(
                width = (maxWidth - start).value,
                height = maxHeight.value,
                inset = inset.value,
                restTop = (inset + headerRoom).value + CARD_TOP_ROOM
            )
        }
        val folding = remember(geometry, listState, density) {
            derivedStateOf {
                val offset = with(density) { listState.firstVisibleItemScrollOffset.toDp() }.value
                when (listState.firstVisibleItemIndex) {
                    0 -> geometry.fold(offset)
                    1 -> geometry.fold(headerRoom.value + offset)
                    else -> 1f
                }
            }
        }
        val fold = remember(folding) { { folding.value } }
        val onFront = remember(geometry, fold, density, start) {
            { at: Offset -> fold() < TURNS_UNTIL && density.frontCard(geometry, start, fold()).contains(at) }
        }
        FoldSettle(deck, listState, geometry, fold)
        val glass = rememberPageGlass()

        // Vertical drags on a card belong to the list under it, which a card in front would
        // otherwise keep them from.
        Box(
            Modifier
                .fillMaxSize()
                .scrollable(listState, Orientation.Vertical, enabled = deck.openKey == null, reverseDirection = true)
                .turnsDeck(deck, model.mover, haptics, onFront)
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .glassSource(glass)
                    .then(if (deck.isPageUp) Modifier.clearAndSetSemantics {} else Modifier)
            ) { list() }
            Box(Modifier.fillMaxSize().padding(start = start)) {
                DeckBar(geometry, fold, glass)
                pinned(Modifier.align(Alignment.TopEnd).padding(top = inset))
                DeckCards(deck, model.mover, geometry, fold, model.actions, model.busy, contentPadding)
            }
        }
    }
}

/** A page let go with the cards half way into the bar carries them the rest of the way, or back. */
@Composable
private fun FoldSettle(deck: DeckState, listState: LazyListState, geometry: DeckGeometry, fold: () -> Float) {
    val density = LocalDensity.current
    val spec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    LaunchedEffect(deck, listState, geometry, fold, density, spec) {
        val travel = with(density) { geometry.foldTravel.dp.toPx() }
        snapshotFlow { listState.isScrollInProgress }.collect { isScrolling ->
            val folded = fold()
            val left = if (folded < IN_BAR) -folded * travel else (1f - folded) * travel
            val isAtRest = !isScrolling && deck.openKey == null
            // A page too short to scroll any further leaves them where they are.
            val canMove = abs(left) >= 1f && (left < 0f || listState.canScrollForward)
            if (!isAtRest || !canMove) return@collect
            // On its own, so that a finger taking the list back ends this scroll and not the watch.
            launch { listState.animateScrollBy(left, spec) }
        }
    }
}

/** The bar the cards fold into: there only once they are nearly in it, and solid to the touch. */
@Composable
private fun BoxScope.DeckBar(geometry: DeckGeometry, fold: () -> Float, glass: HazeState?) {
    val lift = remember(fold) { { ((fold() - BAR_FROM) / (1f - BAR_FROM)).coerceIn(0f, 1f) } }
    val isUp by remember(lift) { derivedStateOf { lift() > 0f } }
    if (!isUp) return
    val scheme = MaterialTheme.colorScheme
    val edge = glassEdgeColor()
    Box(
        Modifier
            .align(Alignment.TopStart)
            .fillMaxWidth()
            .height(geometry.barBottom.dp)
            .pointerInput(Unit) {}
            .then(
                if (glass == null) {
                    Modifier.graphicsLayer { alpha = lift() }.background(scheme.surfaceContainer)
                } else {
                    Modifier.glass(glass, scheme.surfaceContainer, lift)
                }
            )
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(
                    color = edge.copy(alpha = edge.alpha * lift()),
                    topLeft = Offset(0f, size.height - line),
                    size = size.copy(height = line)
                )
            }
    )
}

/** Keeps [HomeDeckModel.deck] in step with [HomeDeckModel.cards]. */
@Composable
internal fun DeckSync(model: HomeDeckModel) {
    val deck = model.deck
    val settle = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    val isClosed = deck.openKey == null
    LaunchedEffect(model.cards, isClosed) {
        // What the open page was about is over: resumed, joined, or dismissed from the page itself.
        if (!isClosed && model.cards.none { it.key == deck.openKey }) model.mover.close()
        deck.sync(model.cards, settle)
    }
}

/** Where the front card is, in the page's own pixels. */
private fun Density.frontCard(geometry: DeckGeometry, start: Dp, fold: Float): Rect = with(geometry) {
    val pose = pose(index = 0, count = 1, turn = 0f, fold = fold)
    val left = start.toPx() + pose.x.dp.toPx()
    val top = pose.y.dp.toPx()
    Rect(left, top, left + widthOf(fold, 0f).dp.toPx(), top + heightOf(fold, 0f).dp.toPx())
}

/** The stack turns only while it still looks like one. */
private const val TURNS_UNTIL = 0.3f
private const val BAR_FROM = 0.82f
