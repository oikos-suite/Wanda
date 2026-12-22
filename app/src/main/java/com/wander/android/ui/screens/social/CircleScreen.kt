package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.ui.components.ConnectedToggleGroup
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.EmptyPage
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.LoadErrorState
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.listInset
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.staticPageGlow

private val PERIODS = listOf("WEEK", "MONTH", "YEAR", "ALL")

/**
 * The circle — you and the friends who share their statistics — as a recap: its anthem, who got
 * there first, what it plays, and how alike its members are.
 */
@Composable
internal fun CircleScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit = {},
    viewModel: CircleViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    Column(modifier = Modifier.fillMaxSize().staticPageGlow()) {
        CircleTopBar(
            contentPadding,
            members = state.recap?.members.orEmpty(),
            lifted = listState.canScrollBackward,
            onBack = onBack
        )

        ConnectedToggleGroup(
            options = PERIODS,
            selected = state.period,
            label = { stringResource(periodLabel(it)) },
            onSelect = viewModel::setPeriod,
            uncheckedContainer = MaterialTheme.colorScheme.surfaceContainerHighest,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        )

        state.error?.let { error ->
            LoadErrorState(
                message = error,
                onRetry = viewModel::load,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (state.feed.isEmpty() && state.recap == null && !state.loading) {
            if (state.error != null) return@Column
            CircleEmpty(contentPadding)
            return@Column
        }

        LazyColumn(
            state = listState,
            contentPadding = contentPadding.listInset(),
            modifier = Modifier.fillMaxSize()
        ) {
            state.recap?.let { recap ->
                recap.anthem?.let { anthem -> item(key = "anthem") { AnthemHeroCard(anthem) } }
                recap.trendsetter?.let { trendsetter -> item(key = "trendsetter") { TrendsetterCard(trendsetter) } }
                if (recap.topArtists.isNotEmpty() || recap.topTracks.isNotEmpty()) {
                    item(key = "charts") { CircleCharts(recap.topArtists, recap.topTracks) }
                }
                if (recap.matrix.isNotEmpty()) tasteCompatibilitySection(recap.matrix)
            }

            if (state.feed.isNotEmpty()) {
                item(key = "feed_header") { SectionTitle(stringResource(R.string.social_lately_circle)) }
                items(count = state.feed.size, key = { index -> "feed_$index" }) { index ->
                    FeedItemCard(
                        state.feed[index],
                        index = index,
                        count = state.feed.size,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}

@Composable
private fun CircleTopBar(contentPadding: PaddingValues, members: List<String>, lifted: Boolean, onBack: () -> Unit) {
    val ring = MaterialTheme.colorScheme.surface
    SubPageHeader(
        title = stringResource(R.string.social_circle),
        onBack = onBack,
        modifier = Modifier.padding(contentPadding.headerInset()),
        lifted = lifted
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
            members.take(MAX_FACES).forEach { member ->
                CuteAvatar(seed = member, size = 32.dp, showBorder = true, borderColor = ring)
            }
        }
    }
}

private fun periodLabel(period: String): Int = when (period) {
    "WEEK" -> R.string.circle_period_week
    "MONTH" -> R.string.circle_period_month
    "YEAR" -> R.string.circle_period_year
    else -> R.string.circle_period_all
}

private const val MAX_FACES = 3

@Composable
private fun CircleEmpty(contentPadding: PaddingValues) {
    EmptyPage(contentPadding.nestedListInset()) {
        EmptyState(
            title = R.string.social_nothing_circle_yet,
            message = R.string.social_friends_appear_here_once_they
        )
    }
}
