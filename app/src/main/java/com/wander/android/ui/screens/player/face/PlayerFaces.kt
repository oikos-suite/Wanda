package com.wander.android.ui.screens.player.face

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wander.android.ui.components.PulledPage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** What stands above the player's controls, which are the same and stay put whichever it is. */
internal enum class PlayerFace { COVER, QUEUE, LYRICS }

/** The springs [PlayerFaces] moves on. */
internal class FaceMotion(
    val opening: FiniteAnimationSpec<Float>,
    val closing: FiniteAnimationSpec<Float>,
    val turning: FiniteAnimationSpec<Float>
)

/**
 * Which face the player shows, and how far it is from the last one: [open] is how far the cover has
 * given its place up, [turn] whether to the queue (0) or to the lyrics (1). Both are moved by a
 * finger or a spring, and are read only while laying out and drawing.
 */
@Stable
internal class PlayerFaces(face: PlayerFace, private val scope: CoroutineScope, private val motion: FaceMotion) :
    PulledPage {
    /** The face asked for, which [open] and [turn] are at or on their way to. */
    var face by mutableStateOf(face)
        private set

    /** 0 the whole cover, 1 the cover in the corner; past 1 for a moment as it springs there. */
    var open by mutableFloatStateOf(if (face == PlayerFace.COVER) 0f else 1f)
        private set

    private val turned = Animatable(if (face == PlayerFace.LYRICS) 1f else 0f)
    val turn: Float get() = turned.value

    /** How far the lyrics alone have come, and the light they are read in. */
    val lyrics: Float get() = open * turn

    /** The line the light is turned to; the lyrics set it as the song goes. */
    var litLine by mutableIntStateOf(0)

    override val isUp: Boolean get() = this.face != PlayerFace.COVER

    /** Anything but the whole cover is on screen. */
    val isOut: Boolean by derivedStateOf { open > 0f || isUp }

    /** The cover has settled in the corner: nothing of its own face is left to draw. */
    val isWhole: Boolean by derivedStateOf { open >= 1f }
    val isQueueShown: Boolean by derivedStateOf { isOut && turn < 1f }
    val isLyricsShown: Boolean by derivedStateOf { isOut && turn > 0f }

    /** The light has taken over the page, so what stands on it is written in white. */
    val isLit: Boolean by derivedStateOf { lyrics > LIT_FROM }

    /** Bumped by every drag and every new animation: one that sees it move on stops. */
    private var generation = 0

    fun show(face: PlayerFace) = head(face, velocity = 0f)

    /** The button of a face that is already up takes it back down. */
    fun toggle(face: PlayerFace) = show(if (this.face == face) PlayerFace.COVER else face)

    /** The whole cover, at once: the player has been put down. */
    fun reset() {
        generation++
        face = PlayerFace.COVER
        open = 0f
    }

    /** Pulls the queue up over the cover by [amount] of the way. */
    fun pullQueue(amount: Float) {
        if (open == 0f) turnTo(0f, spec = null)
        generation++
        open = (open + amount).coerceIn(0f, 1f)
    }

    /** The finger that pulled the queue up let go, at [velocity] in ways a second. */
    fun releaseQueue(velocity: Float) {
        val goesOn = velocity > FLUNG || (velocity > -FLUNG && open > PULLED_ENOUGH)
        head(if (goesOn) PlayerFace.QUEUE else PlayerFace.COVER, velocity)
    }

    override fun pullTo(open: Float) {
        generation++
        this.open = open
    }

    override fun reopen() = head(face, velocity = 0f)

    override fun close(velocity: Float) {
        if (isUp) head(PlayerFace.COVER, velocity)
    }

    private fun head(face: PlayerFace, velocity: Float) {
        val side = if (face == PlayerFace.LYRICS) 1f else 0f
        // From the cover there is nothing to turn away from: the face comes as itself.
        if (face != PlayerFace.COVER) turnTo(side, motion.turning.takeIf { open > 0f })
        this.face = face
        val mine = ++generation
        scope.launch {
            val spec = if (face == PlayerFace.COVER) motion.closing else motion.opening
            try {
                animate(open, if (face == PlayerFace.COVER) 0f else 1f, velocity, spec) { value, _ ->
                    if (generation != mine) throw Superseded
                    // Closing ends as the cover fills its place: a bounce there would lift it off its edges.
                    open = value.coerceAtLeast(0f)
                }
            } catch (_: Superseded) {
                // A drag or a newer animation has `open` now.
            }
        }
    }

    private fun turnTo(side: Float, spec: AnimationSpec<Float>?) {
        scope.launch { if (spec == null) turned.snapTo(side) else turned.animateTo(side, spec) }
    }

    /** Thrown and caught inside [head], and never seen outside it. */
    private object Superseded : CancellationException("another movement took over") {
        private fun readResolve(): Any = Superseded
    }

    private companion object {
        const val LIT_FROM = 0.5f

        /** In ways a second. */
        const val FLUNG = 2f
        const val PULLED_ENOUGH = 0.35f
    }
}
