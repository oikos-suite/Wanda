package com.wander.android.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which row of the menu each kind of action lands in, and in what order the rows come. */
class MenuActionRowsTest {

    @Test
    fun aPlaylistRowsMenuKeepsUpAndDownBesideRemove() {
        val rows = arrangeMenuActions(
            listOf(
                action("playNext", ActionEmphasis.PRIMARY),
                action("queue", ActionEmphasis.SECONDARY),
                action("share", ActionEmphasis.ICON),
                action("playlist", ActionEmphasis.ICON),
                action("download", ActionEmphasis.ICON),
                action("select", ActionEmphasis.ICON),
                action("radio"),
                action("artist"),
                action("album"),
                action("up", ActionEmphasis.ICON),
                action("down", ActionEmphasis.ICON),
                action("remove", ActionEmphasis.DANGER)
            )
        )

        assertEquals(
            listOf(
                "hero: playNext queue",
                "segments: share playlist download select",
                "links: radio artist album",
                "foot: up down | remove"
            ),
            rows.map(::describe)
        )
    }

    @Test
    fun aFullLastGroupKeepsItsOwnRowAndRemoveStandsAlone() {
        val quick = listOf("a", "b", "c", "d").map { action(it, ActionEmphasis.ICON) }
        val rows = arrangeMenuActions(quick + action("remove", ActionEmphasis.DANGER))

        assertEquals(listOf("segments: a b c d", "foot: | remove"), rows.map(::describe))
    }

    @Test
    fun withoutAnythingToRemoveTheLastGroupStaysWithTheOthers() {
        val quick = listOf("a", "b", "c", "d", "e").map { action(it, ActionEmphasis.ICON) }
        val rows = arrangeMenuActions(quick + action("link"))

        assertEquals(listOf("segments: a b c d", "segments: e", "links: link"), rows.map(::describe))
    }

    @Test
    fun twoThingsToRemoveEachGetTheirOwnFoot() {
        val rows = arrangeMenuActions(
            listOf(
                action("up", ActionEmphasis.ICON),
                action("remove", ActionEmphasis.DANGER),
                action("delete", ActionEmphasis.DANGER)
            )
        )

        assertEquals(listOf("segments: up", "foot: | remove", "foot: | delete"), rows.map(::describe))
    }

    @Test
    fun noActionsNoRows() {
        assertEquals(emptyList<MenuRow>(), arrangeMenuActions(emptyList()))
    }

    private fun action(label: String, emphasis: ActionEmphasis = ActionEmphasis.TONAL) =
        MenuAction(Icons.Rounded.Star, label, emphasis) {}

    private fun describe(row: MenuRow): String = when (row) {
        is MenuRow.Hero -> "hero: " + row.actions.labels()
        is MenuRow.Segments -> "segments: " + row.actions.labels()
        is MenuRow.Links -> "links: " + row.actions.labels()
        is MenuRow.Foot -> "foot: " + "${row.segments.labels()} | ${row.danger.label}".trimStart()
    }

    private fun List<MenuAction>.labels() = joinToString(" ") { it.label }
}
