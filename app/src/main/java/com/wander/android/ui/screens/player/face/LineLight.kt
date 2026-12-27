package com.wander.android.ui.screens.player.face

/** How much of a line has been sung. */
internal sealed interface LineLight {
    data object ToCome : LineLight
    data object Whole : LineLight
    class Crossing(val timeMs: Long) : LineLight
}
