package com.wander.android.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.data.model.nameRes
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.ExpressiveRefreshIndicator
import com.wander.android.ui.components.SourceFilterChips
import com.wander.android.ui.screens.home.customize.HomeEditBar
import com.wander.android.ui.screens.home.customize.HomeEditor
import com.wander.android.ui.screens.home.customize.homeEditorShelves
import com.wander.android.ui.screens.home.customize.secondFingerScroll

/** Home once there is music: the greeting, the source chips and the shelves. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeFeed(
    state: HomeUiState,
    viewModel: HomeViewModel,
    editor: HomeEditor,
    listState: LazyListState,
    contentPadding: PaddingValues,
    hasSession: Boolean,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit,
    onLongPress: (UnifiedTrack) -> Unit
) {
    // Held above the LazyColumn so a shelf scrolling off screen does not forget where it was.
    // See [HomeShelfStates].
    val shelfStates = remember { HomeShelfStates() }
    val refreshState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = viewModel::pullToRefresh,
        state = refreshState,
        indicator = {
            ExpressiveRefreshIndicator(
                isRefreshing = state.isRefreshing,
                state = refreshState,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = contentPadding.calculateTopPadding())
            )
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            state = listState,
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(SectionGap),
            modifier = Modifier.fillMaxSize().then(
                if (state.editing) Modifier.secondFingerScroll(listState) else Modifier
            )
        ) {
            item(key = "header", contentType = "header") {
                HomeTop(
                    state = state,
                    viewModel = viewModel,
                    editor = editor,
                    hasSession = hasSession,
                    onOpenSessions = onOpenSessions,
                    onOpenSettings = onOpenSettings
                )
            }

            // Only earns its row when there is more than one backend to choose between.
            if (state.sources.size > 1 && !state.editing) {
                item(key = "sources", contentType = "source-chips") {
                    SourceFilterChips(
                        sources = state.sources,
                        selected = state.selectedSource,
                        onSelect = viewModel::selectSource,
                        label = SourceType::shortNameRes,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }

            if (state.editing) {
                homeEditorShelves(editor, state, viewModel, shelfStates)
            } else if (state.isEmpty) {
                item(key = "filtered_empty", contentType = "empty") { FilteredEmpty(state.selectedSource) }
            } else {
                state.sections.forEach { section ->
                    homeSection(section, viewModel, shelfStates, onLongPress)
                }
            }
        }
    }
}

/** The greeting, or while Home is being customised the bar that says so. */
@Composable
private fun HomeTop(
    state: HomeUiState,
    viewModel: HomeViewModel,
    editor: HomeEditor,
    hasSession: Boolean,
    onOpenSessions: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val fadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val fadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    AnimatedContent(
        targetState = state.editing,
        transitionSpec = { fadeIn(fadeInSpec) togetherWith fadeOut(fadeOutSpec) },
        label = "homeHeader"
    ) { editing ->
        if (editing) {
            HomeEditBar(
                onReset = viewModel.layoutActions::reset,
                onDone = viewModel.layoutActions::stop,
                onAddShelf = { editor.setAddingShelf(true) },
                suggestion = editor.rarelyUsed.takeIf { it.isNotEmpty() }?.let { ids ->
                    val titles = ids.mapNotNull { id ->
                        editor.order.firstOrNull { it.id == id }?.title?.takeIf(String::isNotEmpty)
                    }
                    stringResource(R.string.home_edit_suggestion, titles.joinToString())
                }
            )
        } else {
            HomeHeader(state.greeting, hasSession, onOpenSessions, onOpenSettings)
        }
    }
}

/**
 * The filter leaves nothing. The header and the chips stay: without them, picking a source with
 * nothing in it would strand the user on a dead end with no way back to "All".
 */
@Composable
private fun FilteredEmpty(source: SourceType?) {
    EmptyState(
        title = stringResource(R.string.home_nothing_here_yet),
        message = source
            ?.let { stringResource(R.string.home_source_has_no_tracks, stringResource(it.nameRes)) }
            ?: stringResource(R.string.home_filter_has_no_tracks),
        modifier = Modifier.fillMaxWidth().padding(top = 48.dp)
    )
}

/** Air between Home's shelves: enough that each reads on its own. */
private val SectionGap = 28.dp
