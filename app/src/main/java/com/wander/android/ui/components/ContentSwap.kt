package com.wander.android.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * What a page shows while it loads, then what it loaded: the second fades up through the first,
 * where a plain `when` cuts from one to the other. The rows that land bring their own movement
 * ([arrives]), so the swap itself only fades.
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
    AnimatedContent(
        targetState = state,
        contentKey = kind,
        transitionSpec = { fadeIn(motion.defaultEffectsSpec()) togetherWith fadeOut(motion.fastEffectsSpec()) },
        modifier = modifier,
        label = "contentSwap"
    ) { shown -> content(shown) }
}
