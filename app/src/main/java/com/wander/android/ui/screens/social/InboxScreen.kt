package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.BackLayers
import com.wander.android.ui.components.ContentSwap
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.PagePhase
import com.wander.android.ui.components.WandaNoticeHost
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.rememberLastLive
import com.wander.android.ui.components.staticPageGlow
import kotlinx.coroutines.launch

/**
 * Songs friends handed you, and the ones you handed out, presented as a conversation feed.
 *
 * Drops are messages centered around music — styled as conversational speech bubbles with
 * rich attached playable track cards.
 *
 * The open conversation is *state*, not a destination, which is why back is handled smoothly:
 * tapping back or swiping back with predictive gesture closes the thread with expressive motion.
 */
@Composable
internal fun InboxScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit = {},
    /**
     * Whose conversation to land in, when the caller already knows.
     *
     * Opening a shared song from Activity means one particular exchange; going by way of a list of
     * every exchange, to pick the one just tapped, is a step that exists only because this screen
     * used to be the only way in.
     */
    openWith: String? = null,
    viewModel: InboxViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // Keyed on the argument, so returning to a list this screen was opened *into* does not
    // immediately reopen the thread the back press just left.
    LaunchedEffect(openWith) {
        if (!openWith.isNullOrBlank()) viewModel.openThread(openWith)
    }
    // Only while the thread is open *and* the screen resumed: another screen on top, or the app in
    // the background, means the user is no longer looking at what that friend sends.
    state.openWith?.let { username ->
        LifecycleResumeEffect(username) {
            viewModel.onThreadShown(username)
            onPauseOrDispose { viewModel.onThreadHidden(username) }
        }
    }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val queuedMessage = stringResource(R.string.swipe_added_to_queue)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().staticPageGlow()) {
            InboxHeader(
                state = state,
                // Back closes the open thread first. Leaving the screen from inside one would make
                // the list unreachable without opening the inbox again.
                onBack = { if (state.openWith != null) viewModel.closeThread() else onBack() },
                onShowUnread = {
                    val first = state.threads.indexOfFirst { drop ->
                        (state.unreadByFriend[state.counterpart(drop).lowercase()] ?: 0) > 0
                    }
                    if (first >= 0) scope.launch { listState.animateScrollToItem(first) }
                },
                modifier = Modifier.padding(contentPadding.headerInset()),
                lifted = listState.canScrollBackward
            )

            // The thread opens over the list, which stays composed underneath: a back swipe shrinks
            // the thread into a card and shows the list coming forward behind it.
            BackLayers(
                page = state.openWith,
                onBack = viewModel::closeThread,
                base = {
                    val phase = when {
                        state.threads.isNotEmpty() -> PagePhase.PAGE
                        state.loading -> PagePhase.LOADING
                        else -> PagePhase.EMPTY
                    }
                    ContentSwap(phase, kind = { it }) { shown ->
                        when (shown) {
                            PagePhase.LOADING -> InboxThreadListSkeleton(contentPadding = contentPadding)

                            PagePhase.EMPTY -> EmptyPage(contentPadding.nestedListInset()) {
                                EmptyState(
                                    title = R.string.social_no_conversations_yet,
                                    message = R.string.social_press_hold_any_track_send
                                )
                            }

                            PagePhase.PAGE -> InboxThreadList(
                                state = state,
                                contentPadding = contentPadding,
                                listState = listState,
                                onOpenThread = viewModel::openThread
                            )
                        }
                    }
                }
            ) { username ->
                // Closing clears the conversation at once; the leaving card keeps what it showed.
                val shown = rememberLastLive(state, live = state.openWith == username)
                InboxConversation(
                    state = shown,
                    contentPadding = contentPadding,
                    onPlay = viewModel::play,
                    onQueue = { drop -> viewModel.enqueue(drop, queuedMessage.format(drop.trackTitle)) },
                    onReact = viewModel::react,
                    onRemove = viewModel::remove
                )
            }
        }

        WandaNoticeHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding()
        )
    }
}
