package com.wander.android.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.FlatChip
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.SourceDot
import com.wander.android.ui.components.WandaMenu

/** What to look for, as chips, with the sources to look in behind the button that stays at their end. */
@Composable
internal fun SearchFilterRow(
    focus: SearchFocus,
    onFocus: (SearchFocus) -> Unit,
    sources: List<SourceType>,
    selected: Set<SourceType>,
    onToggleSource: (SourceType) -> Unit,
    onSelectAll: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = PageInset),
            modifier = Modifier.weight(1f).fadesAtEnd()
        ) {
            items(SearchFocus.entries, key = { it }) {
                FlatChip(stringResource(it.label), selected = it == focus, onClick = { onFocus(it) })
            }
        }
        if (sources.size > 1) {
            SearchSourcesButton(sources, selected, onToggleSource, onSelectAll, Modifier.padding(end = 8.dp))
        }
    }
}

/** The button takes the page's loud colour while the search is narrowed to some of the sources. */
@Composable
private fun SearchSourcesButton(
    sources: List<SourceType>,
    selected: Set<SourceType>,
    onToggle: (SourceType) -> Unit,
    onSelectAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    var open by remember { mutableStateOf(false) }
    val isEverywhere = selected.containsAll(sources)
    Box(modifier) {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = stringResource(R.string.search_sources),
                tint = if (isEverywhere) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
            )
        }
        // It stays open while sources are being picked: there are several to turn on and off.
        WandaMenu(expanded = open, onDismissRequest = { open = false }) {
            SourceItem(null, sources, isOn = isEverywhere, onClick = onSelectAll)
            sources.forEach { source ->
                SourceItem(source, sources, isOn = source in selected, onClick = { onToggle(source) })
            }
        }
    }
}

@Composable
private fun SourceItem(source: SourceType?, sources: List<SourceType>, isOn: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(stringResource(source?.shortNameRes ?: R.string.library_source_all)) },
        leadingIcon = { SourceDot(source, sources) },
        trailingIcon = if (isOn) {
            { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        onClick = onClick,
        modifier = Modifier.semantics {
            toggleableState = ToggleableState(isOn)
            role = Role.Checkbox
        }
    )
}

/** Chips scrolled past the end fade out rather than being cut by the button. */
private fun Modifier.fadesAtEnd(): Modifier = graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
    .drawWithCache {
        val fade = FadeWidth.toPx()
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val colors = listOf(Color.Black, Color.Transparent)
        val brush = if (isRtl) {
            Brush.horizontalGradient(colors.reversed(), startX = 0f, endX = fade)
        } else {
            Brush.horizontalGradient(colors, startX = size.width - fade, endX = size.width)
        }
        onDrawWithContent {
            drawContent()
            drawRect(brush, blendMode = BlendMode.DstIn)
        }
    }

private val FadeWidth = 24.dp
