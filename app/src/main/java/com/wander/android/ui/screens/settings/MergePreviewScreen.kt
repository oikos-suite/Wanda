package com.wander.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.data.repository.MergeReport
import com.wander.android.ui.components.ContentSwap
import com.wander.android.ui.components.SectionOverline
import com.wander.android.ui.components.SkeletonBox
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.SubPageLayout
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.pageGlow

/**
 * What the recording migration would do to *this* library, before it does any of it.
 *
 * The migration folds renditions of one performance together and sums their play counts. That is a
 * one-way write over a year of listening, so it is worth seeing the answer against real music
 * rather than trusting that the matcher's fixtures covered the awkward cases. Nothing here writes.
 *
 * Ordered worst-first: groups whose lengths disagree, or whose rows name different albums, come
 * before the obvious merges. Those are where a live take or an alternate mix would be hiding.
 *
 * Flagging a wrong merge without offering anything to do about it would leave the matcher's
 * judgement unappealable, so each rendition can be pinned apart from its group here. That write is
 * the one thing on this screen that touches the database, and it only ever keeps rows *separate*.
 *
 * The page reads like the menu's: a round back button and the title with "nothing is written yet"
 * under it, the counts in one card, then each group as a block of rows with a "Séparer" pill on
 * every rendition, and the pairs kept apart under their own overline with "Réunir".
 */
@Composable
internal fun MergePreviewScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: MergePreviewViewModel = hiltViewModel()
) {
    val report by viewModel.report.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    SubPageLayout(
        insets = contentPadding,
        modifier = Modifier.fillMaxSize().pageGlow(listState),
        header = {
            SubPageHeader(
                title = stringResource(R.string.common_duplicate_recordings),
                subtitle = stringResource(R.string.merge_nothing_written_yet),
                onBack = onBack,
                lifted = listState.canScrollBackward
            )
        }
    ) { top ->
        ContentSwap(report, kind = { it == null }) { current ->
            if (current == null) {
                MergePreviewSkeleton(top)
            } else {
                MergeReportList(current, viewModel, listState, contentPadding, top)
            }
        }
    }
}

@Composable
private fun MergeReportList(
    report: MergeReport,
    viewModel: MergePreviewViewModel,
    listState: LazyListState,
    contentPadding: PaddingValues,
    top: Dp
) {
    LazyColumn(
        state = listState,
        contentPadding = contentPadding.nestedListInset(top),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "summary") { MergeSummary(report) }

        items(report.groups, key = { it.renditions.first().id }) { group ->
            MergeGroupBlock(group, onKeepApart = { viewModel.keepApart(group, it) })
        }

        // A pinned pair is absent from every group above — that is what pinning does — so
        // without this the user could make a pin and then have no way to find or undo it.
        if (report.keptApart.isNotEmpty()) {
            item(key = "kept-apart-header") {
                SectionOverline(
                    stringResource(R.string.settings_kept_apart),
                    padding = PaddingValues(start = 24.dp, end = 24.dp, top = 10.dp)
                )
            }
            items(report.keptApart, key = { "${it.a.id}|${it.b.id}" }) { pair ->
                KeptApartRow(pair, onRejoin = { viewModel.rejoin(pair) })
            }
        }
    }
}

/** The counts' card and the first groups, before the library has been read. */
@Composable
private fun MergePreviewSkeleton(top: Dp) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.padding(top = top).padding(horizontal = 16.dp)
    ) {
        SkeletonBox(Modifier.fillMaxWidth().height(116.dp), shape = RoundedCornerShape(26.dp))
        repeat(LOADING_GROUPS) {
            SkeletonBox(Modifier.fillMaxWidth().height(208.dp), shape = RoundedCornerShape(24.dp))
        }
    }
}

/** What the migration would do, in numbers: rows into recordings, then the parts of that answer. */
@Composable
private fun MergeSummary(report: MergeReport) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(26.dp))
            .padding(20.dp)
    ) {
        Text(
            text = pluralStringResource(
                R.plurals.merge_rows_become_recordings,
                report.trackRows,
                report.trackRows,
                report.recordings
            ),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = listOf(
                pluralStringResource(R.plurals.merge_rows_folded, report.merged, report.merged),
                pluralStringResource(R.plurals.merge_split_likes, report.splitLikes, report.splitLikes),
                pluralStringResource(R.plurals.merge_worth_checking, report.reviewable.size, report.reviewable.size)
            ).joinToString(" · ") + keptApartSummary(report.keptApart.size),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** "1 pair", not "1 pairs". Omitted entirely when the user has pinned nothing. */
@Composable
private fun keptApartSummary(count: Int): String =
    if (count == 0) "" else " · " + pluralStringResource(R.plurals.merge_kept_apart, count, count)

private const val LOADING_GROUPS = 3
