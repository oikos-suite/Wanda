package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.audio.fingerprint.AnalysisFailure
import com.wander.android.core.audio.fingerprint.EmbeddingModelManager
import com.wander.android.data.model.SourceType
import com.wander.android.ui.components.ContentSwap
import com.wander.android.ui.components.SectionOverline
import com.wander.android.ui.components.SkeletonBox
import com.wander.android.ui.components.SkeletonRow
import com.wander.android.ui.components.SubPageHeader
import com.wander.android.ui.components.SubPageLayout
import com.wander.android.ui.components.TrackRow
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.pageGlow

/**
 * What the fingerprint indexer has measured, for someone asking why a hum did not find their song.
 *
 * The page answers in three steps, each one a tap deeper: how much of the library is recognisable
 * (the summary card, with pause and the rules of when to measure joined under it), how far each
 * source has got (one grouped row per source with its own bar), and, once a source is opened, which
 * of its songs are still missing and why that source fills in as it does.
 */
@Composable
internal fun FingerprintsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit = {},
    viewModel: FingerprintsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onMobileData by viewModel.measuresOnMobileData.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    // The source whose songs are listed below the groups, by name so it survives rotation.
    var opened by rememberSaveable { mutableStateOf<SourceType?>(null) }

    SubPageLayout(
        insets = contentPadding,
        modifier = Modifier.fillMaxSize().pageGlow(listState),
        header = {
            SubPageHeader(
                title = stringResource(R.string.settings_fingerprints),
                onBack = onBack,
                lifted = listState.canScrollBackward
            )
        }
    ) { top ->
        ContentSwap(state, kind = { it.isLoading }) { current ->
            if (current.isLoading) {
                FingerprintsSkeleton(top)
            } else {
                LazyColumn(
                    state = listState,
                    contentPadding = contentPadding.nestedListInset(top),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(key = "summary") {
                        FingerprintSummary(
                            state = current,
                            onPausedChange = viewModel::setPaused,
                            rules = MeasureRules(
                                onMobileData = onMobileData,
                                onMobileDataChange = viewModel::setMeasuresOnMobileData,
                                // Only once the model is there; until then its own card offers the download.
                                onRecheckModel = viewModel::verifyRecognitionModel.takeIf {
                                    current.recognitionModel == EmbeddingModelManager.State.Ready
                                }
                            )
                        )
                    }
                    // News only: once the model is downloaded and checked there is nothing to say about it.
                    if (current.recognitionModel != EmbeddingModelManager.State.Ready) {
                        item(key = "model") {
                            RecognitionModelRow(current.recognitionModel, viewModel::downloadRecognitionModel)
                        }
                    }
                    if (current.failures.isNotEmpty()) {
                        item(key = "failures") { FingerprintFailures(current.failures, viewModel::retryFailures) }
                    }
                    sources(current.sections, opened) { source -> opened = source.takeIf { it != opened } }
                    current.sections.firstOrNull { it.source == opened }?.let { openedSongs(it) }
                }
            }
        }
    }
}

/** The count's card and the sources under it, before the index has been read. */
@Composable
private fun FingerprintsSkeleton(top: Dp) {
    Column(modifier = Modifier.padding(top = top + 8.dp)) {
        SkeletonBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(168.dp), RoundedCornerShape(26.dp))
        Column(modifier = Modifier.padding(top = 24.dp)) {
            repeat(LOADING_SOURCES) { SkeletonRow() }
        }
    }
}

private const val LOADING_SOURCES = 4

/** The "Par source" overline and one grouped row per source; a tap opens or closes its songs. */
private fun LazyListScope.sources(
    sections: List<FingerprintSection>,
    opened: SourceType?,
    onToggle: (SourceType) -> Unit
) {
    if (sections.isEmpty()) return
    item(key = "by_source") { SectionOverline(stringResource(R.string.fp_by_source)) }
    itemsIndexed(sections, key = { _, section -> "source_${section.source.name}" }) { index, section ->
        FingerprintSourceRow(
            section = section,
            index = index,
            count = sections.size,
            opened = section.source == opened,
            onClick = { onToggle(section.source) }
        )
    }
}

/** An opened source: why it fills in as it does, then its songs, the unmeasured first. */
private fun LazyListScope.openedSongs(section: FingerprintSection) {
    item(key = "opened_${section.source.name}") {
        Column(modifier = Modifier.animateItem()) {
            SectionOverline(stringResource(section.title))
            Text(
                text = stringResource(section.detail),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
            )
            if (section.failures.isNotEmpty()) SourceFailures(section.failures)
        }
    }
    items(section.rows, key = { it.track.id }) { row ->
        TrackRow(
            track = row.track,
            onPlay = {},
            // Not playable from here: this is a report, and a tap that started music
            // while someone is auditing their index would be a surprise.
            enabled = false,
            fingerprintStatus = row.status,
            modifier = Modifier.animateItem()
        )
    }
}

/** "3 not analysed: Source unreachable (2) · Audio unreadable (1)", for one opened source. */
@Composable
private fun SourceFailures(failures: Map<AnalysisFailure, Int>) {
    val total = failures.values.sum()
    val parts = failures.map { (reason, count) ->
        stringResource(R.string.fp_failure_part, stringResource(reason.label), count)
    }
    Text(
        text = pluralStringResource(R.plurals.fp_source_failures, total, total, parts.joinToString(" · ")),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp)
    )
}
