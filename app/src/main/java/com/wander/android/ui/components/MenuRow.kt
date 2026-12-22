package com.wander.android.ui.components

/**
 * How [ActionButtonGroup] lays out a menu's actions, top to bottom: the hero pair as one connected
 * group, the quick actions as connected groups of up to [SEGMENTS_PER_ROW], the labelled actions as
 * one list, and whatever removes something at the foot.
 */
internal sealed interface MenuRow {
    /** The reason the menu was opened, and the action second to it: one connected pair. */
    data class Hero(val actions: List<MenuAction>) : MenuRow

    /** Quick actions, icon over a short caption, joined into one group. */
    data class Segments(val actions: List<MenuAction>) : MenuRow

    /** Labelled actions that go somewhere or start something: one list, rows a hair apart. */
    data class Links(val actions: List<MenuAction>) : MenuRow

    /**
     * The foot: what removes, beside the last few quick actions when they would otherwise sit on a
     * row of their own (a playlist's "up" and "down" beside its "remove"). [segments] may be empty.
     */
    data class Foot(val segments: List<MenuAction>, val danger: MenuAction) : MenuRow
}

/** The rows [actions] make, in the order they are drawn; see [MenuRow]. */
internal fun arrangeMenuActions(actions: List<MenuAction>): List<MenuRow> {
    val hero = actions.filter { it.emphasis == ActionEmphasis.PRIMARY || it.emphasis == ActionEmphasis.SECONDARY }
    val quick = actions.filter { it.emphasis == ActionEmphasis.ICON }
    val links = actions.filter { it.emphasis == ActionEmphasis.TONAL }
    val danger = actions.filter { it.emphasis == ActionEmphasis.DANGER }

    // A short last group of quick actions keeps the only danger company rather than a row alone.
    val leftOver = quick.chunked(SEGMENTS_PER_ROW).lastOrNull().orEmpty()
    val joinsFoot = danger.size == 1 && leftOver.size in 1..FOOT_SEGMENTS
    val ownRows = if (joinsFoot) quick.dropLast(leftOver.size).chunked(SEGMENTS_PER_ROW) else evenRows(quick)
    return buildList {
        hero.chunked(2).forEach { add(MenuRow.Hero(it)) }
        ownRows.forEach { add(MenuRow.Segments(it)) }
        if (links.isNotEmpty()) add(MenuRow.Links(links))
        if (joinsFoot) {
            add(MenuRow.Foot(leftOver, danger.single()))
        } else {
            danger.forEach { add(MenuRow.Foot(emptyList(), it)) }
        }
    }
}

/** [quick] in as few rows as it takes, as equal as they come: five are three and two, never four and one. */
private fun evenRows(quick: List<MenuAction>): List<List<MenuAction>> {
    if (quick.isEmpty()) return emptyList()
    val rows = (quick.size + SEGMENTS_PER_ROW - 1) / SEGMENTS_PER_ROW
    return quick.chunked((quick.size + rows - 1) / rows)
}

/** Quick actions joined in one group before the next row starts. */
internal const val SEGMENTS_PER_ROW = 4

/** At most this many quick actions share the foot with a danger action. */
private const val FOOT_SEGMENTS = 2
