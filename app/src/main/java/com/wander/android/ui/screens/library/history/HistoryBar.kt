package com.wander.android.ui.screens.library.history

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.HeaderActions
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.glass
import dev.chrisbanes.haze.HazeState
import kotlin.math.roundToInt

/** History's top row, over every level: back, the switch between them, and what can be done here. */
@Composable
internal fun HistoryBar(
    depth: () -> Float,
    onLevel: (HistoryLevel) -> Unit,
    onBack: () -> Unit,
    actions: List<MenuAction>,
    glass: HazeState?,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp).height(BarHeight)
    ) {
        FilledIconButton(
            onClick = onBack,
            shapes = IconButtonDefaults.shapes(),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = scheme.surfaceContainerHigh,
                contentColor = scheme.onSurface
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { LevelSwitch(depth, onLevel, glass) }
        if (actions.isNotEmpty()) HeaderActions(actions)
    }
}

/** Year, month, day: the pill under the chosen one moves with the zoom itself, pinch included. */
@Composable
private fun LevelSwitch(depth: () -> Float, onLevel: (HistoryLevel) -> Unit, glass: HazeState?) {
    val scheme = MaterialTheme.colorScheme
    val chosen by remember(depth) {
        derivedStateOf { depth().roundToInt().coerceIn(0, HistoryLevel.entries.lastIndex) }
    }
    val ground = if (glass == null) {
        Modifier.background(scheme.surfaceContainerHigh)
    } else {
        Modifier.glass(glass, scheme.surfaceContainerHigh)
    }
    Box(Modifier.widthIn(max = SwitchWidth).height(48.dp).clip(CircleShape).then(ground).padding(4.dp)) {
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val width = constraints.maxWidth / HistoryLevel.entries.size
                    val pill = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                    layout(constraints.maxWidth, pill.height) {
                        pill.placeWithLayer(0, 0) { translationX = depth() * width }
                    }
                }
                .fillMaxHeight()
                .background(scheme.primary, CircleShape)
        )
        Row(Modifier.selectableGroup()) {
            HistoryLevel.entries.forEach { level ->
                val isChosen = level.ordinal == chosen
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(
                            selected = isChosen,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) { onLevel(level) }
                ) {
                    Text(
                        text = stringResource(level.label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isChosen) scheme.onPrimary else scheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val HistoryLevel.label: Int
    get() = when (this) {
        HistoryLevel.YEAR -> R.string.history_level_year
        HistoryLevel.MONTH -> R.string.history_level_month
        HistoryLevel.DAY -> R.string.history_level_day
    }

internal val BarHeight = 56.dp
private val SwitchWidth = 232.dp
