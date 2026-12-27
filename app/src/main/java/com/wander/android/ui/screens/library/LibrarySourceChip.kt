package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.FlatChip
import com.wander.android.ui.components.SourceMenu

/**
 * Where the Library's lists come from, as the first chip of the filter row: its source's colour and
 * name, or every source's, and an arrow that turns over while its menu is open. The menu lists
 * every source with the chosen one checked; one choice for every section, as before.
 */
@Composable
internal fun LibrarySourceChip(sources: List<SourceType>, selected: SourceType?, onSelect: (SourceType?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val name = stringResource(selected?.shortNameRes ?: R.string.library_source_all)
    Box {
        // Filled once narrowed to one source, so the row says at a glance that it is narrowed.
        FlatChip(label = name, selected = selected != null, onClick = { open = true }, opensMenu = true)
        SourceMenu(
            expanded = open,
            sources = sources,
            selected = selected,
            onDismiss = { open = false },
            onSelect = { source ->
                open = false
                onSelect(source)
            }
        )
    }
}
