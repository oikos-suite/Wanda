package com.wander.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * What a page shows while it loads, then what it loaded: the second fades up through the first,
 * where a plain `when` cuts from one to the other. The rows that land bring their own movement
 * ([arrives]), so the swap itself only fades, and the placeholder lingers under them: gone at
 * once, it left the page blank for the beat before the first row showed.
 *
 * It cuts while the page itself is still moving in: what it loaded is then part of that motion,
 * and its cover's flight ([sharedArtwork]) starts from the first frame.
 *
 * It runs when [kind] changes, a page going from loading to loaded, not each time what was loaded
 * is refreshed.
 */
@Composable
internal fun <S> ContentSwap(
    state: S,
    kind: (S) -> Any?,
    modifier: Modifier = Modifier,
    content: @Composable (S) -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val page = LocalDestinationScope.current?.transition
    AnimatedContent(
        targetState = state,
        contentKey = kind,
        transitionSpec = {
            val swap = if (page != null && page.currentState != page.targetState) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                fadeIn(motion.fastEffectsSpec()) togetherWith fadeOut(motion.slowEffectsSpec())
            }
            // Both are page-sized; a size animated between them would only clip the one arriving.
            swap using null
        },
        modifier = modifier,
        label = "contentSwap"
    ) { shown -> content(shown) }
}
