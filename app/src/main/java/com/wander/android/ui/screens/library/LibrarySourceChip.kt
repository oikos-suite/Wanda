package com.wander.android.ui.screens.library

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.SourceType
import com.wander.android.data.model.shortNameRes
import com.wander.android.ui.components.color

/**
 * Where the Library's lists come from, as the first chip of the filter row: its source's colour and
 * name, or every source's, and an arrow that turns over while its menu is open. The menu lists
 * every source with the chosen one checked; one choice for every section, as before.
 */
@Composable
internal fun LibrarySourceChip(sources: List<SourceType>, selected: SourceType?, onSelect: (SourceType?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val turn by animateFloatAsState(
        targetValue = if (open) HALF_TURN else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "sourceChipArrow"
    )
    val name = stringResource(selected?.shortNameRes ?: R.string.library_source_chip_all)
    val scheme = MaterialTheme.colorScheme
    Box {
        FilterChip(
            // Filled once narrowed to one source, so the row says at a glance that it is narrowed.
            selected = selected != null,
            onClick = { open = true },
            label = { Text(name, maxLines = 1, softWrap = false) },
            leadingIcon = { SourceDot(selected, sources) },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier
                        .size(ArrowSize)
                        .graphicsLayer { rotationZ = turn }
                )
            },
            shape = RoundedCornerShape(8.dp),
            colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = scheme.surfaceContainerHighest,
                selectedLabelColor = scheme.onSurface,
                selectedTrailingIconColor = scheme.onSurface
            ),
            modifier = Modifier.semantics { role = Role.DropdownList }
        )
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

/** "All sources" then each source, the chosen one checked. */
@Composable
private fun SourceMenu(
    expanded: Boolean,
    sources: List<SourceType>,
    selected: SourceType?,
    onDismiss: () -> Unit,
    onSelect: (SourceType?) -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(18.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        (listOf<SourceType?>(null) + sources).forEach { source ->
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
    }
}

/** A source's colour as a dot; every source's colours around one for "all". */
@Composable
private fun SourceDot(source: SourceType?, sources: List<SourceType>) {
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
private val ArrowSize = 18.dp
private const val HALF_TURN = 180f
