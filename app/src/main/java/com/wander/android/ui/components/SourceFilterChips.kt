package com.wander.android.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.nameRes

/**
 * "All" plus one option per connected backend, on one track with a single pill that slides and
 * stretches from the old choice to the new one. The track scrolls sideways when the backends do
 * not all fit. Choosing the chosen backend again goes back to "All".
 */
@Composable
fun SourceFilterChips(
    sources: List<SourceType>,
    selected: SourceType?,
    onSelect: (SourceType?) -> Unit,
    modifier: Modifier = Modifier,
    /** When false the row still occupies its space but does not respond — see `LibraryScreen`. */
    enabled: Boolean = true,
    /** Home passes `SourceType::shortNameRes` — the row is narrower there and can't spare the width. */
    label: (SourceType) -> Int = SourceType::nameRes
) {
    val options = remember(sources) { listOf<SourceType?>(null) + sources }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        SlidingPillTrack(
            count = options.size,
            selected = options.indexOf(selected),
            onSelect = { index -> options[index].let { onSelect(if (it == selected) null else it) } },
            enabled = enabled
        ) { index, chosen ->
            val source = options[index]
            SourceChipMark(source, chosen)
            Text(
                text = stringResource(source?.let(label) ?: R.string.common_all),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * What a source chip leads with: the source's own badge, always — so the row reads by shape and
 * colour before its labels are read — and the check only on "All", which has no badge of its own.
 * Shared by this track and Search's [SourceToggleChips], so the two never drift apart again.
 */
@Composable
internal fun SourceChipMark(source: SourceType?, checked: Boolean) {
    val gap = Modifier.padding(end = 6.dp)
    if (source == null) ToggleCheck(checked, gap) else SourceIcon(source, gap, size = SourceMarkSize)
}

private val SourceMarkSize = 24.dp
