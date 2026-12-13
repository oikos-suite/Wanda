package com.wander.android.ui.screens.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.ConnectedGap
import com.wander.android.ui.components.ConnectedSegment

/**
 * The tabs under what is playing, as one connected pair like the menu's buttons: the picked one
 * filled with the theme's primary, the other a neutral surface. [meta] sits on its own line under
 * them — how long is left, or how much has played.
 */
@Composable
internal fun QueueTabsHeader(
    selected: QueueTab,
    onSelect: (QueueTab) -> Unit,
    meta: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
            modifier = Modifier.fillMaxWidth().height(TabHeight).selectableGroup()
        ) {
            QueueTab.entries.forEachIndexed { index, tab ->
                val picked = tab == selected
                val scheme = MaterialTheme.colorScheme
                ConnectedSegment(
                    onClick = { onSelect(tab) },
                    container = if (picked) scheme.primary else scheme.surfaceContainerHighest,
                    content = if (picked) scheme.onPrimary else scheme.onSurface,
                    outerCorner = TabHeight / 2,
                    first = index == 0,
                    last = index == QueueTab.entries.lastIndex,
                    modifier = Modifier.semantics {
                        role = Role.Tab
                        this.selected = picked
                    }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Icon(tab.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }
        }
        Box(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 14.dp, bottom = 10.dp)) { meta() }
    }
}

private val TabHeight = 52.dp
