package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** How loudly an action is drawn — and so where [ActionButtonGroup] places it. */
enum class ActionEmphasis {
    /** The reason the menu was opened. Big, filled, first row. */
    PRIMARY,

    /** Worth the first row too, but second to [PRIMARY]. */
    SECONDARY,

    /** Goes somewhere or starts something: a row of the menu's list, with its full label. */
    TONAL,

    /** A quick action that reads from its icon and a word — share, download. Joined in short groups. */
    ICON,

    /** Removes or deletes something. Always last, in the error colour. */
    DANGER
}

@Immutable
class MenuAction(
    val icon: ImageVector,
    val label: String,
    val emphasis: ActionEmphasis = ActionEmphasis.TONAL,
    /**
     * Non-null for an on/off setting — the sleep timer. A toggle that is on is filled with the
     * container colour of the theme's primary, so its state reads at a glance and the label never
     * has to say "(active)".
     */
    val selected: Boolean? = null,
    /** A word for a quick action whose [label] is too long under its icon; read aloud as [label]. */
    val caption: String? = null,
    /** For a row of the list: what it leads to, under [label] — the artist's name under "Artist". */
    val detail: String? = null,
    val onClick: () -> Unit
)

/**
 * The body of every context menu, as M3 Expressive connected button groups rather than a flat
 * list: the hero pair joined at the top, quick actions joined in groups of an icon over a word,
 * the actions that lead somewhere as one list, and whatever removes something at the foot.
 * Pressing a button widens it and its neighbours give way, on a spring.
 *
 * Callers hand over a flat list tagged with [ActionEmphasis]; the arrangement is decided in
 * [arrangeMenuActions] so every menu in the app has the same shape.
 */
@Composable
fun ActionButtonGroup(actions: List<MenuAction>, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(RowGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        arrangeMenuActions(actions).forEach { row ->
            when (row) {
                is MenuRow.Hero -> ConnectedGroup(
                    actions = row.actions,
                    size = ConnectedSize.HERO,
                    // The reason the menu was opened takes a little more of the row.
                    weights = row.actions.map { if (it.emphasis == ActionEmphasis.PRIMARY) HERO_WEIGHT else 1f },
                    modifier = Modifier.fillMaxWidth()
                )
                is MenuRow.Segments -> ConnectedGroup(
                    actions = row.actions,
                    size = ConnectedSize.SEGMENT,
                    text = { it.caption ?: it.label },
                    modifier = Modifier.fillMaxWidth()
                )
                is MenuRow.Links -> MenuLinkGroup(row.actions)
                is MenuRow.Foot -> FootRow(row)
            }
        }
    }
}

/** What removes, alone across the row, or beside the last few quick actions. */
@Composable
private fun FootRow(row: MenuRow.Foot) {
    if (row.segments.isEmpty()) {
        ConnectedGroup(listOf(row.danger), ConnectedSize.FOOT, Modifier.fillMaxWidth())
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(FootGap), modifier = Modifier.fillMaxWidth()) {
        ConnectedGroup(
            actions = row.segments,
            size = ConnectedSize.FOOT,
            text = { it.caption ?: it.label },
            modifier = Modifier.weight(FOOT_SEGMENTS_WEIGHT)
        )
        ConnectedGroup(
            actions = listOf(row.danger),
            size = ConnectedSize.FOOT,
            text = { it.caption ?: it.label },
            modifier = Modifier.weight(1f)
        )
    }
}

private val RowGap = 8.dp
private val FootGap = 8.dp

/** The primary action's share of the hero row, against 1 for the action beside it. */
private const val HERO_WEIGHT = 1.15f

/** The quick actions' share of the foot, against 1 for what removes. */
private const val FOOT_SEGMENTS_WEIGHT = 1.7f
