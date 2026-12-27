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
import androidx.compose.ui.unit.offset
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

    /** Filled in for the tab being shown, where the icon has an inside to fill. */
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
    Box(propagateMinConstraints = true) {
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

/**
 * The icon, and the name coming out beside it. Asked how wide it would like to be, a tab says what
 * these two need; [BarTabs] gives it that and its share of what is left of the row.
 */
@Composable
private fun TabFace(tab: BarTab, name: String, amount: () -> Float, modifier: Modifier) {
    val scheme = MaterialTheme.colorScheme
    // Over the second half of the way, by when the pill is under them.
    val shown = { ((amount() - HALF_WAY) / HALF_WAY).coerceIn(0f, 1f) }
    Layout(
        content = {
            // Two icons, one fading into the other: the outline, and the same thing filled in.
            Icon(tab.icon, null, Modifier.graphicsLayer { alpha = 1f - shown() }, scheme.onSurface)
            Icon(tab.shownIcon, null, Modifier.graphicsLayer { alpha = shown() }, scheme.onSurface)
            BasicText(
                text = name,
                style = MaterialTheme.typography.labelLarge.copy(color = scheme.onSurface, fontSize = NameSize),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {}.graphicsLayer { alpha = shown() }
            )
        },
        modifier = modifier
    ) { measurables, constraints ->
        val edge = TabSize.roundToPx()
        val icon = IconSize.roundToPx()
        val top = (edge - icon) / 2
        val textStart = top + icon + IconToName.roundToPx()
        val end = NameEnd.roundToPx()
        val (still, selected) = measurables.take(2).map { it.measure(Constraints.fixed(icon, icon)) }
        val text = measurables[2].measure(
            constraints.copy(minWidth = 0, minHeight = 0).offset(horizontal = -(textStart + end))
        )
        val needed = lerp(edge, textStart + text.width + end, amount())
        val width = needed.coerceIn(constraints.minWidth, constraints.maxWidth)
        // In the middle of the room the row gives it.
        val spare = ((width - needed) / 2).coerceAtLeast(0)
        layout(width, edge) {
            still.placeRelative(spare + top, top)
            selected.placeRelative(spare + top, top)
            text.placeRelative(spare + textStart, (edge - text.height) / 2)
        }
    }
}

private val IconSize = 24.dp
private val IconToName = 8.dp
private val NameEnd = 16.dp
private val NameSize = 15.sp
private const val HALF_WAY = 0.5f
