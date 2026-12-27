package com.wander.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.WandaMenu
import com.wander.android.ui.components.color

/** "All sources" then each source, the chosen one checked. */
@Composable
internal fun SourceMenu(
    expanded: Boolean,
    sources: List<SourceType>,
    selected: SourceType?,
    onDismiss: () -> Unit,
    onSelect: (SourceType?) -> Unit,
    /** What else the button opens, under the sources. */
    foot: @Composable ColumnScope.() -> Unit = {}
) {
    WandaMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        sources.withAll().forEach { source ->
            val chosen = source == selected
            DropdownMenuItem(
                text = { Text(stringResource(source?.shortNameRes ?: R.string.library_source_all)) },
                leadingIcon = { SourceDot(source, sources) },
                trailingIcon = if (chosen) {
                    { Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                } else {
                    null
                },
                onClick = { onSelect(source) },
                modifier = Modifier.semantics {
                    this.selected = chosen
                    role = Role.RadioButton
                }
            )
        }
        foot()
    }
}

/** A source's colour as a dot; every source's colours around one for "all". */
@Composable
internal fun SourceDot(source: SourceType?, sources: List<SourceType>) {
    val fill = if (source != null) {
        SolidColor(source.color)
    } else {
        Brush.sweepGradient(sources.map { it.color } + sources.first().color)
    }
    Box(
        modifier = Modifier
            .size(DotSize)
            .background(fill, CircleShape)
    )
}

private val DotSize = 10.dp

/** "All sources" first, where there is more than one to choose from. */
private fun List<SourceType>.withAll(): List<SourceType?> = if (isEmpty()) emptyList() else listOf(null) + this
