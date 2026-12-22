package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import com.wander.android.ui.components.PulledPage
import com.wander.android.ui.components.PulledPageBack
import com.wander.android.ui.screens.player.OVERLAY_GONE_AT
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * How far the player has turned into its lyrics: 0 the player, 1 the words with the cover in the
 * corner. Whether they are up is the player sheet's to say; this only follows.
 */
@Stable
internal class LyricsOpening(
    isUp: Boolean,
    private val scope: CoroutineScope,
    private val opening: AnimationSpec<Float>,
    private val closing: AnimationSpec<Float>,
    private val onClose: () -> Unit
) : PulledPage {
    // Closing ends as the cover fills its place again: a bounce there would show the light round it.
    private val open = Animatable(if (isUp) 1f else 0f).apply { updateBounds(lowerBound = 0f) }
    private var leavingAt = 0f

    override var isUp by mutableStateOf(isUp)
        private set

    /** Past 1 for a moment as it springs open; read it while laying out or drawing. */
    val amount: Float get() = open.value

    /** True while any of the lyrics is on screen. */
    val isShown: Boolean by derivedStateOf { this.isUp || open.value > 0f }

    /** True once the lyrics hide the whole player: nothing of it need be drawn. */
    val isWhole: Boolean by derivedStateOf { open.value >= 1f }

    /** True from when the buttons over the cover have faded: from there on the header is what takes touches. */
    val isUnderWay: Boolean by derivedStateOf { open.value >= OVERLAY_GONE_AT }

    /** How tall the player's cover is, which the lyrics' own copy leaves from. Set as it is laid out. */
    var coverHeight by mutableIntStateOf(0)

    suspend fun follow(isUp: Boolean) {
        this.isUp = isUp
        open.animateTo(if (isUp) 1f else 0f, if (isUp) opening else closing, leavingAt.also { leavingAt = 0f })
    }

    override fun pullTo(open: Float) {
        scope.launch { this@LyricsOpening.open.snapTo(open) }
    }

    override fun reopen() {
        scope.launch { open.animateTo(1f, opening) }
    }

    override fun close(velocity: Float) {
        if (!isUp) return
        leavingAt = velocity
        onClose()
    }
}

@Composable
internal fun rememberLyricsOpening(isUp: Boolean, onToggle: () -> Unit): LyricsOpening {
    val scope = rememberCoroutineScope()
    val motion = MaterialTheme.motionScheme
    val toggle by rememberUpdatedState(onToggle)
    val opening = remember(scope, motion) {
        LyricsOpening(isUp, scope, motion.defaultSpatialSpec(), motion.fastSpatialSpec()) { toggle() }
    }
    LaunchedEffect(opening, isUp) { opening.follow(isUp) }
    PulledPageBack(opening)
    return opening
}
