package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * One card of the stack, and the page it grows into: the same picture and the same words all the
 * way. The picture becomes the page's head and the words move down onto its sheet, so nothing is
 * swapped or faded over. Folded away, only the picture is left.
 *
 * The parts are placed by hand from [DeckState]'s values, read while measuring and placing.
 */
@Composable
internal fun DeckCard(
    card: HomeCard,
    index: Int,
    deck: DeckState,
    geometry: DeckGeometry,
    fold: () -> Float,
    actions: DeckActions,
    busy: DeckBusy,
    insets: PaddingValues,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    pull: NestedScrollConnection,
    modifier: Modifier = Modifier
) {
    val look = rememberDeckLook(card)
    val words = deckWords(card)
    val isOpen = deck.openKey == card.key
    val opening = { deck.openOf(card) }
    val arrival = deck.motionOf(card.key).arrival
    val focus = {
        val depth = depthOf(index, deck.cards.size, deck.turn.value)
        val near = if (depth >= 0f) (1f - depth).coerceAtLeast(0f) else 1f
        lerp(near * arrival.value.coerceIn(0f, 1f), 1f, max(fold(), opening().coerceIn(0f, 1f)))
    }
    val scroll = remember(isOpen) { ScrollState(0) }
    var wordsHeight by remember { mutableIntStateOf(0) }
    val room = if (card is HomeCard.LiveJam || card is HomeCard.Replay) WIDE_BUTTON_ROOM else ROUND_BUTTON_ROOM
    val veil = MaterialTheme.colorScheme.background

    Layout(
        contents = listOf(
            { DeckScene(card, look, geometry, focus) },
            {
                if (isOpen) {
                    DeckPage(card, geometry, scroll, wordsHeight, opening, actions, busy, insets, pull)
                }
            },
            {
                DeckWordsColumn(
                    words = words,
                    isLive = card is HomeCard.LiveJam,
                    ink = look.ink,
                    opening = opening,
                    modifier = Modifier.onSizeChanged { wordsHeight = it.height }
                )
            },
            { DeckCardButton(card, look, busy, actions, onOpen) },
            { if (card is HomeCard.Resume && card.durationMs > 0L) DeckProgress(card, look.ink) },
            { if (isOpen) DeckBackButton(onClose) }
        ),
        modifier = modifier
            .background(look.ground)
            .drawWithContent {
                drawContent()
                val dim = geometry.pose(index, deck.cards.size, deck.turn.value, fold(), open = opening()).dim
                if (dim > 0f) drawRect(veil, alpha = dim.coerceIn(0f, 1f))
            }
    ) { slots, constraints ->
        val (scenes, pages, texts, buttons, progress) = slots
        val backs = slots.last()
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val open = opening()
        val opened = open.coerceIn(0f, 1f)
        val lettering = (1f - fold() * LETTERING_FOLD).coerceIn(0f, 1f)
        val pageWidth = geometry.width.dp.roundToPx()
        val hero = geometry.heroHeight.dp.roundToPx()

        val picture = scenes.map { scene ->
            scene.measure(
                if (card.isCover) {
                    Constraints.fixed(width, lerp(height.toFloat(), hero.toFloat(), open).roundToInt().coerceAtLeast(0))
                } else {
                    Constraints.fixed(geometry.cardWidth.dp.roundToPx(), CARD_HEIGHT.dp.roundToPx())
                }
            )
        }
        val sheet = pages.map { it.measure(Constraints.fixed(pageWidth, geometry.height.dp.roundToPx())) }
        val atRest = geometry.cardWidth.dp.toPx() - room.toPx()
        val textWidth = lerp(atRest, pageWidth - TextInset.toPx() * 2, opened).roundToInt().coerceAtLeast(0)
        val text = texts.map { it.measure(Constraints(maxWidth = textWidth)) }
        val button = buttons.map { it.measure(Constraints()) }
        val line = progress.map {
            val length = (width - ProgressEnd.roundToPx() - TextInset.roundToPx()).coerceAtLeast(0)
            it.measure(Constraints.fixed(length, 4.dp.roundToPx()))
        }
        val back = backs.map { it.measure(Constraints()) }

        layout(width, height) {
            val scrolled = scroll.value
            picture.forEach {
                val grown = width / it.width.toFloat()
                it.placeWithLayer(0, 0) {
                    translationY = -scrolled * PARALLAX
                    if (!card.isCover) {
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = grown
                        scaleY = grown
                        // Drawn for the top of a card, it comes down to the middle of the page's taller head.
                        val spare = hero - WordsOverlap.toPx() - width * SCENE_HEIGHT
                        translationY += opened * (spare / 2).coerceAtLeast(0f)
                    }
                }
            }
            sheet.forEach {
                it.placeWithLayer((width - pageWidth) / 2, lerp(SheetRise.toPx(), 0f, open).roundToInt()) {
                    alpha = (opened * 2.4f - 0.5f).coerceIn(0f, 1f)
                }
            }
            text.forEach {
                val foot = if (progress.isEmpty()) TextInset else ProgressRoom
                val rest = height - it.height - foot.toPx()
                val onSheet = hero - WordsOverlap.toPx() - scrolled
                it.placeWithLayer(TextInset.roundToPx(), lerp(rest, onSheet, open).roundToInt()) {
                    alpha = max(lettering, opened)
                }
            }
            val shown = lettering * (1f - opened * 4f).coerceIn(0f, 1f)
            if (shown > 0.01f) {
                button.forEach {
                    val x = width - it.width - ButtonInset.roundToPx()
                    it.placeWithLayer(x, height - it.height - ButtonFoot.roundToPx()) {
                        alpha = shown
                    }
                }
                line.forEach {
                    it.placeWithLayer(TextInset.roundToPx(), height - it.height - TextInset.roundToPx()) {
                        alpha = shown
                    }
                }
            }
            if (opened > 0.67f) {
                back.forEach {
                    it.placeWithLayer(12.dp.roundToPx(), geometry.inset.dp.roundToPx() + 4.dp.roundToPx()) {
                        alpha = opened * 3f - 2f
                    }
                }
            }
        }
    }
}

@Composable
private fun DeckScene(card: HomeCard, look: DeckLook, geometry: DeckGeometry, focus: () -> Float) {
    val width = geometry.cardWidth.dp
    Box {
        when (card) {
            is HomeCard.Resume -> CoverScene(card.artworkUrl, look.ground, geometry.width.dp)
            is HomeCard.NewAlbum -> CoverScene(card.album.artworkUrl, look.ground, geometry.width.dp)
            is HomeCard.Picks -> FanScene(card.tracks, width, focus)
            is HomeCard.LiveJam -> JamScene(card.jam.members, width, focus)
            is HomeCard.Replay -> ReplayScene(card.year, card.months, look.ink, width, focus)
        }
    }
}

/** Whether the card's picture is a cover, which fills whatever shape the card takes. */
private val HomeCard.isCover: Boolean get() = this is HomeCard.Resume || this is HomeCard.NewAlbum

private val TextInset = 20.dp
private val ROUND_BUTTON_ROOM = 104.dp
private val WIDE_BUTTON_ROOM = 150.dp
private val ProgressEnd = 88.dp
private val ProgressRoom = 38.dp
private val ButtonInset = 16.dp
private val ButtonFoot = 18.dp
private val SheetRise = 150.dp

/** How far up the head picture the words start: just inside the sheet that overlaps it. */
private val WordsOverlap = 16.dp

/** How far down a drawn scene reaches, as a share of the card's width. */
private const val SCENE_HEIGHT = 0.6f

/** The words are gone well before the card is a thumbnail. */
private const val LETTERING_FOLD = 3.2f
private const val PARALLAX = 0.5f
