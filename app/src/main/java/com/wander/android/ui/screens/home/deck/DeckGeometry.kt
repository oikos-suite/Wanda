package com.wander.android.ui.screens.home.deck

import androidx.compose.runtime.Immutable
import androidx.compose.ui.util.lerp
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Where every card of Home's stack sits, worked out from a few numbers and nothing else: how far
 * the stack has been turned, how far the page has scrolled it away, how far a card has opened. All
 * in dp, so it can be tested without a screen.
 */
@Immutable
internal class DeckGeometry(
    val width: Float,
    val height: Float,
    /** The status bar's height: the folded row and an open page's button clear it. */
    val inset: Float,
    /** Where the front card's top edge rests before any scrolling. */
    val restTop: Float
) {
    val cardWidth: Float = (width - SIDE * 2).coerceAtMost(MAX_CARD_WIDTH)
    private val cardLeft = (width - cardWidth) / 2

    /** How tall the picture at the top of an open card is. */
    val heroHeight: Float = height * HERO_SHARE

    /** The foot of the bar the stack folds into. */
    val barBottom: Float = inset + BAR_HEIGHT

    /** How far the page scrolls before the stack is all the way in the bar. */
    val foldTravel: Float = max(1f, restTop + CARD_HEIGHT + FOLD_CLEARANCE - barBottom)

    /** 0 with the stack at rest, 1 once it is a row of thumbnails in the bar. */
    fun fold(scrolled: Float): Float = (scrolled / foldTravel).coerceIn(0f, 1f)

    /** A card's size, folding into its thumbnail and [open]ing into the whole page. */
    fun widthOf(fold: Float, open: Float): Float = lerp(lerp(cardWidth, THUMB, fold), width, open)

    fun heightOf(fold: Float, open: Float): Float = lerp(lerp(CARD_HEIGHT, THUMB, fold), height, open)

    /**
     * The whole placement of the card at [index] of [count], with the stack turned by [turn] cards.
     * [arrival] brings it in from below, [open] is this card's own opening.
     */
    fun pose(index: Int, count: Int, turn: Float, fold: Float, arrival: Float = 1f, open: Float = 0f): CardPose {
        val depth = depthOf(index, count, turn)
        val stacked = if (depth >= 0f) behind(depth) else leaving(-depth, count, fold)
        val unfolded = 1f - fold
        val opened = open.coerceIn(0f, 1f)
        val below = (1f - arrival) * ARRIVAL_DROP
        val tilt = (1f - arrival) * if (index % 2 == 0) -ARRIVAL_TILT else ARRIVAL_TILT
        val x = lerp(cardLeft, THUMB_START + index * THUMB_PITCH, fold) + stacked.x * unfolded
        val y = lerp(restTop, inset + THUMB_TOP, fold) + (stacked.y + below) * unfolded
        return CardPose(
            x = lerp(x, 0f, open),
            y = lerp(y, 0f, open),
            scale = lerp(lerp(1f, stacked.scale, unfolded), 1f, opened),
            rotation = (stacked.rotation + tilt) * unfolded * (1f - opened),
            // Round almost to the end: pulled down a little, a page already looks like the card it is.
            corner = lerp(lerp(CARD_CORNER, THUMB_CORNER, fold), 0f, opened * opened * opened * opened),
            dim = stacked.dim * unfolded * (1f - opened),
            alpha = lerp(stacked.alpha, 1f, max(fold, opened)),
            layer = if (open > 0f) OPEN_LAYER else stacked.layer
        )
    }

    /** A card waiting its turn: a step up and a step back for each one before it. */
    private fun behind(depth: Float) = CardPose(
        y = -depth * STEP_UP,
        scale = 1f - depth * STEP_BACK,
        dim = depth.coerceAtMost(1f) * FIRST_DIM + (depth - 1f).coerceIn(0f, 1f) * NEXT_DIM,
        alpha = 1f - (depth - VISIBLE_BEHIND).coerceIn(0f, 1f),
        layer = FRONT_LAYER - depth
    )

    /**
     * The front card on its way out to the left, [gone] of the way. In a stack of up to three its
     * place at the back is in plain sight, so the last stretch of the way is spent fading in there.
     */
    private fun leaving(gone: Float, count: Int, fold: Float): CardPose {
        val back = count - 1f
        if (back <= VISIBLE_BEHIND && gone > REJOIN_FROM) {
            val rejoined = (gone - REJOIN_FROM) / (1f - REJOIN_FROM)
            val waiting = behind(back)
            return waiting.copy(alpha = waiting.alpha * rejoined, y = lerp(0f, waiting.y, rejoined))
        }
        val vanishFrom = if (back <= VISIBLE_BEHIND) REJOIN_FROM - VANISH else 1f - VANISH
        return CardPose(
            x = -gone * LEAVE_REACH,
            y = gone * LEAVE_DROP,
            rotation = -gone * LEAVE_TILT,
            alpha = lerp(1f - ((gone - vanishFrom) / VANISH).coerceIn(0f, 1f), 1f, fold),
            layer = FRONT_LAYER + 1f
        )
    }
}

/** Where one card is drawn; see [DeckGeometry.pose]. */
@Immutable
internal data class CardPose(
    val x: Float = 0f,
    val y: Float = 0f,
    val scale: Float = 1f,
    val rotation: Float = 0f,
    val corner: Float = 0f,
    /** How much of the page's own colour covers it. */
    val dim: Float = 0f,
    val alpha: Float = 1f,
    /** Which card is drawn over which: higher is nearer. */
    val layer: Float = 0f
)

/**
 * How many cards are in front of the one at [index]: 0 for the front card, negative (down to -1)
 * for one on its way out. The stack goes round, so the card that leaves comes back last.
 */
internal fun depthOf(index: Int, count: Int, turn: Float): Float {
    if (count <= 1) return 0f
    val depth = (index - turn).mod(count.toFloat())
    return if (depth > count - 1) depth - count else depth
}

/** Which card is in front with the stack turned by [turn]. */
internal fun frontIndex(count: Int, turn: Float): Int = if (count == 0) 0 else turn.roundToInt().mod(count)

/**
 * Where a drag that started on card [from] settles when let go at [turn] with [velocity] cards a
 * second: at most one card away, so a hard flick never skips one.
 */
internal fun settleTurn(from: Int, turn: Float, velocity: Float): Int =
    (turn + velocity * FLING_SECONDS).roundToInt().coerceIn(from - 1, from + 1)

internal const val CARD_HEIGHT = 340f
internal const val CARD_TOP_ROOM = 12f

/** How far a finger travels to turn the stack by one card. */
internal const val TURN_TRAVEL = 290f

internal const val BAR_HEIGHT = 72f
private const val SIDE = 20f
private const val MAX_CARD_WIDTH = 460f
private const val CARD_CORNER = 28f
private const val HERO_SHARE = 0.52f
private const val STEP_UP = 15f
private const val STEP_BACK = 0.065f
private const val FIRST_DIM = 0.3f
private const val NEXT_DIM = 0.22f
private const val VISIBLE_BEHIND = 2f
private const val LEAVE_REACH = 440f
private const val LEAVE_DROP = 26f
private const val LEAVE_TILT = 13f
private const val REJOIN_FROM = 0.8f
private const val VANISH = 0.15f
private const val ARRIVAL_DROP = 560f
private const val ARRIVAL_TILT = 7f
private const val THUMB = 44f
private const val THUMB_CORNER = 14f
private const val THUMB_START = 20f
private const val THUMB_PITCH = 52f
private const val THUMB_TOP = 16f
private const val FOLD_CLEARANCE = 16f
private const val FRONT_LAYER = 10f
private const val OPEN_LAYER = 20f
private const val FLING_SECONDS = 0.16f
