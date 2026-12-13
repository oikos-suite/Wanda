package com.wander.android.ui.screens.social

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.groupedListItem

/**
 * A device on the off-grid screen as a grouped row: a round badge, its name and state, and the
 * row's action at the end. A long press, when given, is offered to screen readers as an action too.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun OffGridRow(
    index: Int,
    count: Int,
    badge: @Composable () -> Unit,
    headline: String,
    supporting: String,
    onLongClick: (() -> Unit)? = null,
    longClickLabel: String? = null,
    trailing: @Composable RowScope.() -> Unit
) {
    val press = if (onLongClick != null && longClickLabel != null) {
        Modifier
            .combinedClickable(onClick = {}, onLongClickLabel = longClickLabel, onLongClick = onLongClick)
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(longClickLabel) {
                        onLongClick()
                        true
                    }
                )
            }
    } else {
        Modifier
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .groupedListItem(index, count)
            .then(press)
            .heightIn(min = 68.dp)
            .padding(start = 10.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
    ) {
        badge()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = headline,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}
