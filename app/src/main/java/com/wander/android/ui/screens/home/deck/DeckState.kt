package com.wander.android.ui.screens.home.deck

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * What the stack is doing: which cards it holds, how far it is turned, which one is open. The
 * values that move are read while laying out and drawing only, so a turn or an opening never
 * recomposes a card, and nothing at all runs once they settle.
 */
@Stable
internal class DeckState(private var wanted: String? = null, seen: List<String> = emptyList()) {
    var cards by mutableStateOf<List<HomeCard>>(emptyList())
        private set

    /** How many cards the stack has been turned by. It only ever counts on; the stack goes round. */
    val turn = Animatable(0f)

    /** The open card, from the moment it starts to grow until it is back in the stack. */
    var openKey by mutableStateOf<String?>(null)
        private set

    /** How far [openKey] has grown into its page. */
    val open = Animatable(0f)

    /** True from the tap until the page starts to close: the dock steps aside for as long. */
    var isPageUp by mutableStateOf(false)
        private set

    private val motions = HashMap<String, CardMotion>()
    private val arrived = seen.toMutableSet()

    /** Whether the user has turned the stack: from then on, the card in front is theirs to choose. */
    private var isTurnedByHand = false

    val front: Int get() = frontIndex(cards.size, turn.value)

    /** The arrival and press of the card [key]. One the user has already seen is simply there. */
    fun motionOf(key: String): CardMotion = motions.getOrPut(key) { CardMotion(arrived = key in arrived) }

    fun markArrived(key: String) {
        arrived += key
    }

    /** A finger has taken hold of the stack. */
    fun onGrab() {
        isTurnedByHand = true
        wanted = null
    }

    /**
     * Takes in what the app knows now. Cards that are still here change in place, and the one in
     * front stays in front; when it is the one that went, it leaves the way a swipe would send it.
     * Until the stack has been turned by hand a new first card comes round to the front, since the
     * order is by what matters now. While a card is open the stack keeps its members, so a page is
     * never pulled from under a reader.
     */
    suspend fun sync(next: List<HomeCard>, settle: AnimationSpec<Float>) {
        if (openKey != null) {
            cards = cards.map { old -> next.firstOrNull { it.key == old.key } ?: old }
            return
        }
        val gone = cards.getOrNull(front)?.takeIf { old -> next.none { it.key == old.key } }
        if (gone != null && next.isNotEmpty() && cards.size > 1) {
            try {
                turn.animateTo(turn.value.roundToInt() + 1f, settle)
            } catch (_: CancellationException) {
                // A finger took the stack over. Unless this whole call was cancelled, go on without
                // the card: what it stood for is gone either way.
                currentCoroutineContext().ensureActive()
            }
        }
        val front = wanted?.takeIf { key -> next.any { it.key == key } } ?: cards.getOrNull(front)?.key
        val place = next.indexOfFirst { it.key == front }.coerceAtLeast(0)
        cards = next
        turn.snapTo(place.toFloat())
        if (place > 0 && !isTurnedByHand && wanted == null) {
            markArrived(next.first().key)
            motionOf(next.first().key).arrival.snapTo(1f)
            turn.animateTo(0f, settle)
        }
    }

    /**
     * How far [card] has grown. Its spring may carry it past the page's size, where there is nothing
     * left to show, but it may well sink a little below the card's as it lands back in the stack.
     */
    fun openOf(card: HomeCard): Float = if (openKey == card.key) open.value.coerceAtMost(1f) else 0f

    suspend fun open(key: String, spec: AnimationSpec<Float>) {
        if (openKey != null) return
        openKey = key
        isPageUp = true
        open.animateTo(1f, spec)
    }

    /** Back up to a whole page, after a pull or a back swipe that was let go too early. */
    suspend fun reopen(spec: AnimationSpec<Float>) {
        open.animateTo(1f, spec)
    }

    /** Back into the stack, carrying on at [velocity] pages a second from a drag let go. */
    suspend fun close(spec: AnimationSpec<Float>, velocity: Float = 0f) {
        isPageUp = false
        open.animateTo(0f, spec, velocity)
        openKey = null
    }

    companion object {
        val Saver: Saver<DeckState, Any> = listSaver(
            save = { listOf(it.cards.getOrNull(it.front)?.key.orEmpty()) + it.arrived },
            restore = { DeckState(wanted = it.first().ifEmpty { null }, seen = it.drop(1)) }
        )
    }
}

/** One card's own movement, apart from the stack's. */
@Stable
internal class CardMotion(arrived: Boolean) {
    /** 0 below the screen, 1 in place. */
    val arrival = Animatable(if (arrived) 1f else 0f)

    /** 1 with a finger on it. */
    val press = Animatable(0f)
}

@Composable
internal fun rememberDeckState(): DeckState = rememberSaveable(saver = DeckState.Saver) { DeckState() }
