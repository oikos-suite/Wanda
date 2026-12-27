package com.wander.android.ui.bar

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.ui.components.rememberHaptics
import com.wander.android.ui.navigation.DockItem
import com.wander.android.ui.navigation.DockShortcut
import com.wander.android.ui.navigation.DockShortcutPopover
import com.wander.android.ui.navigation.DockShortcutsState
import com.wander.android.ui.navigation.TopLevelDestination
import com.wander.android.ui.navigation.holdForShortcuts

/** One of the bar's tabs: Home, which is always there, or a [DockItem] the user keeps in it. */
internal data class BarTab(val item: DockItem?) {
    val route: String get() = item?.route ?: TopLevelDestination.HOME.route

    @get:StringRes
    val label: Int get() = item?.label ?: R.string.nav_home

    val icon: ImageVector get() = item?.icon ?: Icons.Outlined.Home

    /** Filled in for the page being shown; only the pages with tabs ever are. */
    val shownIcon: ImageVector
        get() = when (item) {
            null -> Icons.Rounded.Home
            DockItem.LIBRARY -> Icons.Rounded.LibraryMusic
            DockItem.FRIENDS -> Icons.Rounded.People
            DockItem.HISTORY, DockItem.STATS, DockItem.SETTINGS -> item.icon
        }
}

/**
 * A tab: its icon, and its name beside it as far as it is selected ([amount], read while laying
 * out). The pill under it is the row's, which moves it from tab to tab. Held, a tab with
 * [shortcuts] offers them just above it.
 */
@Composable
internal fun BarTabButton(
    tab: BarTab,
    isSelected: Boolean,
    amount: () -> Float,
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
    val name = stringResource(tab.label)
    val holdLabel = stringResource(R.string.dock_shortcuts)
    val holding = if (shortcuts.isEmpty()) {
        Modifier
    } else {
        Modifier.holdForShortcuts(held, haptics) { row -> shortcuts.getOrNull(row)?.let(pick) }
    }
    // A Box of the tab's own size, so the shortcuts stand over the tab rather than the row.
    Box {
        TabFace(
            tab = tab,
            name = name,
            amount = amount,
            modifier = Modifier
                .clip(CircleShape)
                .then(holding)
                .clickable(role = Role.Tab) {
                    haptics.toggled(isSelected)
                    onClick()
                }
                .semantics {
                    contentDescription = name
                    selected = isSelected
                    if (shortcuts.isNotEmpty()) {
                        onLongClick(holdLabel) {
                            held.open = true
                            true
                        }
                    }
                }
        )
        DockShortcutPopover(held, shortcuts, onPick = pick)
    }
}

/** The icon stays where it is; the name comes out from behind the tab's end. */
@Composable
private fun TabFace(tab: BarTab, name: String, amount: () -> Float, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    // Over the second half of the way, by when the pill is under them: they are the pill's colour's ink.
    val shown = { ((amount() - HALF_WAY) / HALF_WAY).coerceIn(0f, 1f) }
    Layout(
        content = {
            // Two icons, one fading into the other: a tint that eased would compose the tab each frame.
            Icon(tab.icon, null, Modifier.graphicsLayer { alpha = 1f - shown() }, scheme.onSurface)
            Icon(tab.shownIcon, null, Modifier.graphicsLayer { alpha = shown() }, scheme.onPrimary)
            BasicText(
                text = name,
                style = MaterialTheme.typography.labelLarge.copy(color = scheme.onPrimary, fontSize = NameSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {}.graphicsLayer { alpha = shown() }
            )
        },
        modifier = modifier
    ) { measurables, constraints ->
        val edge = TabSize.roundToPx()
        val icon = IconSize.roundToPx()
        val start = (edge - icon) / 2
        val textStart = start + icon + IconToName.roundToPx()
        val end = NameEnd.roundToPx()
        val (still, selected) = measurables.take(2).map { it.measure(Constraints.fixed(icon, icon)) }
        val text = measurables[2].measure(
            Constraints(maxWidth = (constraints.maxWidth - textStart - end).coerceAtLeast(0))
        )
        val width = lerp(edge, textStart + text.width + end, amount()).coerceIn(edge, maxOf(edge, constraints.maxWidth))
        layout(width, edge) {
            still.placeRelative(start, start)
            selected.placeRelative(start, start)
            text.placeRelative(textStart, (edge - text.height) / 2)
        }
    }
}

private val IconSize = 24.dp
private val IconToName = 8.dp
private val NameEnd = 16.dp
private val NameSize = 15.sp
private const val HALF_WAY = 0.5f
