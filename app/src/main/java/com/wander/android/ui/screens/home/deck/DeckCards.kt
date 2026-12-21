package com.wander.android.ui.screens.home.deck

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.backResistance
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The cards themselves, over the whole page. This node takes no touches of its own, so whatever
 * shows between the cards is still the page's to handle.
 */
@Composable
internal fun DeckCards(
    deck: DeckState,
    mover: DeckMover,
    geometry: DeckGeometry,
    fold: () -> Float,
    actions: DeckActions,
    busy: DeckBusy,
    insets: PaddingValues,
    modifier: Modifier = Modifier
) {
    val cards = deck.cards
    val pull = rememberPagePull(deck, mover)
    DeckArrival(deck)
    PredictiveBackHandler(enabled = deck.isPageUp) { events ->
        try {
            events.collect { mover.pullTo(1f - backResistance(it.progress) * BACK_SHRINK) }
            mover.close()
        } catch (cancelled: CancellationException) {
            mover.reopen()
            throw cancelled
        }
    }

    Layout(
        content = {
            cards.forEachIndexed { index, card ->
                key(card.key) {
                    DeckCard(
                        card = card,
                        index = index,
                        deck = deck,
                        geometry = geometry,
                        fold = fold,
                        actions = actions,
                        busy = busy,
                        insets = insets,
                        onOpen = { mover.open(card.key) },
                        onClose = { mover.close() },
                        pull = pull,
                        modifier = Modifier.deckTouch(card, index, deck, mover, fold)
                    )
                }
            }
        },
        modifier = modifier.fillMaxSize()
    ) { measurables, constraints ->
        val folded = fold()
        val placeables = measurables.mapIndexed { index, measurable ->
            val open = deck.openOf(cards[index])
            measurable.measure(
                Constraints.fixed(
                    geometry.widthOf(folded, open).dp.roundToPx().coerceAtLeast(0),
                    geometry.heightOf(folded, open).dp.roundToPx().coerceAtLeast(0)
                )
            )
        }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEachIndexed { index, placeable ->
                val motion = deck.motionOf(cards[index].key)
                fun pose() = geometry.pose(
                    index, cards.size, deck.turn.value, fold(), motion.arrival.value, deck.openOf(cards[index])
                )
                val now = pose()
                if (now.alpha > INVISIBLE) {
                    placeable.placeWithLayer(0, 0, zIndex = now.layer) {
                        val pose = pose()
                        val size = pose.scale * (1f - PRESS_SINK * motion.press.value)
                        translationX = pose.x.dp.toPx()
                        translationY = pose.y.dp.toPx()
                        scaleX = size
                        scaleY = size
                        rotationZ = pose.rotation
                        alpha = pose.alpha
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        shape = RoundedCornerShape(pose.corner.coerceAtLeast(0f).dp)
                        clip = true
                    }
                }
            }
        }
    }
}

/** A tap opens the front card, brings another to the front, or opens any of them from the bar. */
@Composable
private fun Modifier.deckTouch(
    card: HomeCard,
    index: Int,
    deck: DeckState,
    mover: DeckMover,
    fold: () -> Float
): Modifier {
    val touch = remember { MutableInteractionSource() }
    val isPressed by touch.collectIsPressedAsState()
    val pressSpec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    val motion = deck.motionOf(card.key)
    LaunchedEffect(motion, isPressed) { motion.press.animateTo(if (isPressed) 1f else 0f, pressSpec) }

    val isInReach by remember(deck, index, fold) { derivedStateOf { deck.front == index || fold() > IN_BAR } }
    val words = deckWords(card)
    val next = stringResource(R.string.home_deck_next_card)
    val previous = stringResource(R.string.home_deck_previous_card)
    val touchable = clickable(
        interactionSource = touch,
        indication = null,
        enabled = deck.openKey == null,
        onClickLabel = stringResource(R.string.home_deck_open_card)
    ) {
        if (isInReach) mover.open(card.key) else mover.turnBy(depthOf(index, deck.cards.size, deck.turn.value).roundToInt())
    }
    return when {
        deck.openKey == card.key -> touchable
        deck.openKey != null || !isInReach -> touchable.clearAndSetSemantics {}
        else -> touchable.semantics {
            contentDescription = "${words.label}, ${words.title}, ${words.detail}"
            if (deck.cards.size > 1) {
                customActions = listOf(
                    CustomAccessibilityAction(next) { mover.turnBy(1).let { true } },
                    CustomAccessibilityAction(previous) { mover.turnBy(-1).let { true } }
                )
            }
        }
    }
}

/** Deals in the cards that have not been seen yet, the one at the back first. */
@Composable
private fun DeckArrival(deck: DeckState) {
    val spec = MaterialTheme.motionScheme.slowSpatialSpec<Float>()
    LaunchedEffect(deck.cards.map { it.key }) {
        deck.cards.map { it.key }
            .asReversed()
            .filter { deck.motionOf(it).arrival.value < 1f }
            .forEachIndexed { order, key ->
                deck.markArrived(key)
                launch {
                    delay(DEAL_AFTER_MS + order * DEAL_STEP_MS)
                    deck.motionOf(key).arrival.animateTo(1f, spec)
                }
            }
    }
}

/** Past this much of the fold the cards are thumbnails side by side, each in plain reach. */
internal const val IN_BAR = 0.5f
private const val INVISIBLE = 0.01f
private const val PRESS_SINK = 0.035f
private const val BACK_SHRINK = 0.14f
private const val DEAL_AFTER_MS = 120L
private const val DEAL_STEP_MS = 70L
