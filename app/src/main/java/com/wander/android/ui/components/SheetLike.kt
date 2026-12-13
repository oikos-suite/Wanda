package com.wander.android.ui.components

/** The heart beside a track's name in its menu: whether it is liked, and what a tap does. */
internal class SheetLike(val liked: Boolean, val onToggle: () -> Unit)
