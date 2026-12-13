package com.wander.android.ui.screens.library

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.bouncySpec
import com.wander.android.ui.components.rememberHaptics

/**
 * Play all and Shuffle for the library's tracks, as one floating connected pair in the thumb's
 * corner. It grows out of the corner when there is something to play and shrinks back into it when
 * there isn't.
 */
@Composable
internal fun LibraryPlayShufflePill(
    visible: Boolean,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    bottomInset: Dp,
    modifier: Modifier = Modifier
) {
    val haptics = rememberHaptics()
    val effects = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val corner = TransformOrigin(1f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(end = 16.dp, bottom = bottomInset + 16.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        // Bouncy, not just fast-spatial: the same spring the dock row and the mini player use for
        // their own appear/disappear, so this corner pair grows and shrinks with the same lively
        // character as the rest of the shell's chrome rather than reading as a flatter, separate
        // animation next to them. Scale and fade only — never `expandVertically`/`shrinkVertically`,
        // which is the "collapsing frame" look this is deliberately not.
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(effects) + scaleIn(bouncySpec(), initialScale = 0.4f, transformOrigin = corner),
            exit = fadeOut(effects) + scaleOut(bouncySpec(), targetScale = 0.4f, transformOrigin = corner)
        ) {
            // The album pages' connected pair, floating: play all, wide and labelled, and shuffle
            // beside it. One fixed pill casts the shadow, so the segments can reshape under the
            // finger without the shadow following them.
            ConnectedGroup(
                actions = listOf(
                    MenuAction(
                        Icons.Rounded.PlayArrow,
                        stringResource(R.string.common_play_all),
                        ActionEmphasis.PRIMARY,
                        onClick = {
                            haptics.confirmed()
                            onPlayAll()
                        }
                    ),
                    MenuAction(
                        Icons.Rounded.Shuffle,
                        stringResource(R.string.library_shuffle_all),
                        ActionEmphasis.SECONDARY,
                        onClick = {
                            haptics.confirmed()
                            onShuffle()
                        }
                    )
                ),
                size = ConnectedSize.FOOT,
                weights = listOf(PLAY_WEIGHT, 1f),
                text = { if (it.emphasis == ActionEmphasis.PRIMARY) it.label else "" },
                modifier = Modifier
                    .width(PairWidth)
                    .shadow(PairElevation, CircleShape)
            )
        }
    }
}

private val PairWidth = 200.dp
private val PairElevation = 6.dp

/** Play all takes most of the pair: it is the one with a label. */
private const val PLAY_WEIGHT = 2.4f
