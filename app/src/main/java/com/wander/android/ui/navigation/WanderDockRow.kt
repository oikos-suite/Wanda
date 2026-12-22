package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.FixedHeightText
import com.wander.android.ui.components.GLASS_CONTROL_ALPHA
import com.wander.android.ui.components.Haptics
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.components.rememberPressScale

/**
 * The height of both dock controls, and the width of the square one.
 */
val DockControlSize = 56.dp

/** The margin around the dock row, applied equally on all four sides. */
private val DockInset = 12.dp

/**
 * Height of the dock's second row. Fixed, so the sheet above it can reserve exactly this much.
 */
val DockRowHeight = DockControlSize + DockInset * 2

/**
 * The dock's second row: one search field, with Library and Friends beside it.
 *
 * Library has its own button because the search field only reaches the library by *taking focus*
 * so the sole way to get there from the dock used to be to start typing, which opens the keyboard
 * and puts the screen into a search that was never wanted. The button navigates and nothing else.
 */
@Composable
fun WanderDockRow(
    currentRoute: String?,
    query: String,
    items: List<DockItem>,
    onOpenItem: (DockItem) -> Unit,
    onOpenLibrary: () -> Unit,
    onQueryChange: (String) -> Unit,
    onListen: () -> Unit,
    /** Told when the field gains or loses focus — the library offers recent searches meanwhile. */
    onSearchFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    focusSearch: Boolean = false,
    onSearchFocusRequested: () -> Unit = {},
    shortcutsOf: (DockItem) -> List<DockShortcut> = { emptyList() },
    onOpenShortcut: (DockShortcut) -> Unit = {}
) {
    var focused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(currentRoute) {
        if (currentRoute != TopLevelDestination.LIBRARY.route) focusManager.clearFocus()
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(DockInset),
        modifier = modifier
            .fillMaxWidth()
            .height(DockRowHeight)
            .padding(DockInset)
    ) {
        FixedHeightText {
            DockSearchField(
                query = query,
                onQueryChange = onQueryChange,
                onListen = onListen,
                onFocusChanged = { hasFocus ->
                    focused = hasFocus
                    onSearchFocusChanged(hasFocus)
                    if (hasFocus) onOpenLibrary()
                },
                focusRequested = focusSearch,
                onFocusRequestHandled = onSearchFocusRequested,
                modifier = Modifier
                    .weight(1f)
                    .height(DockControlSize)
            )
        }

        val motion = MaterialTheme.motionScheme
        AnimatedVisibility(
            visible = !focused,
            enter = expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.Start) +
                fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.7f),
            exit = shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.Start) +
                fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.7f)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(DockInset)) {
                items.forEach { item ->
                    // Keyed so a shortcut keeps its own animation state when the order changes.
                    key(item) {
                        DockIconButton(
                            icon = item.icon,
                            contentDescription = stringResource(item.label),
                            selected = currentRoute == item.route,
                            label = item.name.lowercase(),
                            onClick = { onOpenItem(item) },
                            shortcuts = shortcutsOf(item),
                            onShortcut = onOpenShortcut
                        )
                    }
                }
            }
        }
    }
}

/**
 * One of the dock's square buttons. [label] only names the animations for the tooling. Held, a
 * button with [shortcuts] offers them just above it ([DockShortcutPopover]).
 */
@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    shortcuts: List<DockShortcut>,
    onShortcut: (DockShortcut) -> Unit
) {
    val haptics = rememberHaptics()
    val held = remember { DockShortcutsState() }
    val pick = { shortcut: DockShortcut ->
        held.close()
        onShortcut(shortcut)
    }
    val holding = shortcutsHold(shortcuts, held, haptics, pick)
    val interactionSource = remember { MutableInteractionSource() }
    val pressScale by rememberPressScale(interactionSource, label = "${label}PressScale")

    val scale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.92f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "${label}Scale"
    )
    val container by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest.let {
                if (LocalGlass.current == null) it else it.copy(alpha = GLASS_CONTROL_ALPHA)
            }
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = stringResource(R.string.common_container, label)
    )
    val content by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = stringResource(R.string.common_content, label)
    )

    // A Box of the button's own size, so the shortcuts anchor to the button rather than the row.
    Box {
        FilledIconButton(
            onClick = {
                haptics.toggled(selected)
                onClick()
            },
            interactionSource = interactionSource,
            shape = MaterialTheme.shapes.large,
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = container,
                contentColor = content
            ),
            modifier = Modifier
                .size(DockControlSize)
                .then(holding)
                .graphicsLayer {
                    scaleX = scale * pressScale
                    scaleY = scale * pressScale
                }
        ) {
            Icon(icon, contentDescription = contentDescription)
        }
        DockShortcutPopover(held, shortcuts, onPick = pick)
    }
}

/** The long press that opens [shortcuts] just above the button, or nothing when it has none. */
@Composable
private fun shortcutsHold(
    shortcuts: List<DockShortcut>,
    held: DockShortcutsState,
    haptics: Haptics,
    pick: (DockShortcut) -> Unit
): Modifier {
    if (shortcuts.isEmpty()) return Modifier
    val label = stringResource(R.string.dock_shortcuts)
    return Modifier
        .holdForShortcuts(held, haptics) { row -> shortcuts.getOrNull(row)?.let(pick) }
        .semantics {
            onLongClick(label) {
                held.open = true
                true
            }
        }
}
