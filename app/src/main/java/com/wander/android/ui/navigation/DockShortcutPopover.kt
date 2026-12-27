package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.wander.android.ui.components.GlassSurface
import com.wander.android.ui.components.LocalGlass

/**
 * A dock button's shortcuts, floating just above it and aligned to its end, so the finger that
 * held the button only has to slide up. The row under the finger fills in as it crosses; see
 * [holdForShortcuts] for how the finger picks one without lifting.
 */
@Composable
internal fun DockShortcutPopover(
    state: DockShortcutsState,
    shortcuts: List<DockShortcut>,
    onPick: (DockShortcut) -> Unit
) {
    if (!state.open) return
    val density = LocalDensity.current
    SideEffect {
        state.count = shortcuts.size
        state.listTop = with(density) { ListPadding.toPx() }
        state.rowHeight = with(density) { RowHeight.toPx() }
    }
    val gap = with(density) { PopoverGap.roundToPx() }
    val position = remember(state, gap) { AboveButton(state, gap) }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = state::close,
        // Not focusable: the finger that opened it is still down on the button, and must stay there.
        properties = PopupProperties(focusable = false)
    ) {
        val shown = remember { MutableTransitionState(false) }.apply { targetState = true }
        AnimatedVisibility(
            visibleState = shown,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) + scaleIn(
                animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                initialScale = 0.8f,
                transformOrigin = TransformOrigin(1f, 1f)
            )
        ) {
            GlassSurface(
                state = LocalGlass.current,
                shape = RoundedCornerShape(PopoverCorner),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shadowElevation = 8.dp,
                modifier = Modifier.width(PopoverWidth)
            ) {
                Column(modifier = Modifier.padding(vertical = ListPadding)) {
                    shortcuts.forEachIndexed { index, shortcut ->
                        ShortcutRow(shortcut, hovered = state.hovered == index) { onPick(shortcut) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutRow(shortcut: DockShortcut, hovered: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val fill by animateColorAsState(
        targetValue = if (hovered) scheme.secondaryContainer else Color.Transparent,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "shortcutRow"
    )
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(RowCorner))
            .background(fill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Icon(
            imageVector = shortcut.icon,
            contentDescription = null,
            tint = if (hovered) scheme.onSecondaryContainer else scheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = stringResource(shortcut.label),
            style = MaterialTheme.typography.titleSmall,
            color = if (hovered) scheme.onSecondaryContainer else scheme.onSurface,
            maxLines = 1
        )
    }
}

/** Just above the button, its end edge on the button's, kept inside the window. */
private class AboveButton(private val state: DockShortcutsState, private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val start = if (layoutDirection == LayoutDirection.Ltr) {
            anchorBounds.right - popupContentSize.width
        } else {
            anchorBounds.left
        }
        val x = start.coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val y = (anchorBounds.top - gap - popupContentSize.height).coerceAtLeast(0)
        state.placed = IntRect(IntOffset(x, y), popupContentSize)
        return IntOffset(x, y)
    }
}

private val PopoverWidth = 216.dp
private val PopoverCorner = 28.dp
private val PopoverGap = 12.dp
private val ListPadding = 8.dp
private val RowHeight = 52.dp
private val RowCorner = 18.dp
