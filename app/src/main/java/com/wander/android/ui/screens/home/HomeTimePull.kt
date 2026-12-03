package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.model.PastStep
import com.wander.android.ui.components.ExpressiveRefreshIndicator
import com.wander.android.ui.components.rememberHaptics

/**
 * Home, pulled down. A short pull refreshes it as it always has; pulling further walks a dial back
 * through yesterday, a week, a month and a year ago, and letting go on one of those replaces Home
 * with what was playing at this time of day back then, until "Back to now".
 *
 * The pull has no button, so each step is also a custom accessibility action, handed to [content]
 * to put on whatever a screen reader lands on first.
 */
@Composable
internal fun HomeTimePull(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    viewModel: TimePullViewModel = hiltViewModel(),
    content: @Composable (pastActions: List<CustomAccessibilityAction>) -> Unit
) {
    val moments by viewModel.moments.collectAsStateWithLifecycle()
    val opened by viewModel.opened.collectAsStateWithLifecycle()
    val pull = rememberTimePullState(
        settle = MaterialTheme.motionScheme.defaultSpatialSpec(),
        onStart = viewModel::prefetch,
        onRelease = { notch ->
            when {
                notch == TimeNotch.REFRESH -> onRefresh()
                notch.step != null -> viewModel.open(notch.step)
            }
        }
    )
    PullHaptics(pull)

    val labels = PastStep.entries.map { stringResource(R.string.home_time_open_a11y, stringResource(it.label())) }
    val actions = remember(labels, viewModel) {
        PastStep.entries.zip(labels) { step, label ->
            CustomAccessibilityAction(label) {
                viewModel.open(step)
                true
            }
        }
    }

    val fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = opened,
        contentKey = { it?.step },
        transitionSpec = {
            (fadeIn(fadeInSpec) + scaleIn(fadeInSpec, initialScale = ENTER_SCALE)) togetherWith fadeOut(fadeOutSpec)
        },
        modifier = modifier.fillMaxSize(),
        label = "homeTimePull"
    ) { moment ->
        if (moment != null) {
            PastMomentPage(
                moment = moment,
                contentPadding = contentPadding,
                onBack = viewModel::close,
                onPlay = viewModel::play
            )
        } else {
            Box(Modifier.fillMaxSize().nestedScroll(pull.connection)) {
                val pulling by remember(pull) { derivedStateOf { pull.offset > 0f } }
                Box(Modifier.fillMaxSize().graphicsLayer { translationY = pull.offset }) { content(actions) }
                if (pulling) TimeDial(pull, moments, top = contentPadding.calculateTopPadding())
                RefreshIndicator(isRefreshing, Modifier.align(Alignment.TopCenter))
            }
        }
    }
}

/** A tick each time the pull reaches a notch that does something when let go. */
@Composable
private fun PullHaptics(pull: TimePullState) {
    val haptics = rememberHaptics()
    LaunchedEffect(pull.notch) {
        if (pull.notch != TimeNotch.NONE) haptics.tick()
    }
}

/** The usual refresh shape, held in view for as long as a refresh started by the pull runs. */
@Composable
private fun RefreshIndicator(isRefreshing: Boolean, modifier: Modifier) {
    val state = rememberPullToRefreshState()
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) state.animateToThreshold() else state.animateToHidden()
    }
    ExpressiveRefreshIndicator(isRefreshing = isRefreshing, state = state, modifier = modifier)
}

private const val ENTER_SCALE = 0.96f
