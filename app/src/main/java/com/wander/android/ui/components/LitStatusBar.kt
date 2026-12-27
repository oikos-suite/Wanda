package com.wander.android.ui.components

import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.view.WindowCompat
import com.wander.android.ui.theme.LocalDarkTheme
import java.util.WeakHashMap

/**
 * White status bar icons over the shaded top of a cover, which is dark in the light theme too. They
 * are the theme's own again as soon as the cover is less than wholly [shown], and once the last of
 * the covers asking for them has gone: a page and the one it opens both do for the length of a flight.
 */
@Composable
internal fun LitStatusBar(isLit: Boolean, shown: () -> Float) {
    val window = LocalActivity.current?.window ?: return
    val isOpen by remember(shown) { derivedStateOf { shown() >= 1f } }
    if (LocalDarkTheme.current || !isLit || !isOpen) return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        litWindows[window] = (litWindows[window] ?: 0) + 1
        bars.isAppearanceLightStatusBars = false
        onDispose {
            val left = (litWindows[window] ?: 1) - 1
            litWindows[window] = left
            if (left == 0) bars.isAppearanceLightStatusBars = true
        }
    }
}

/** How many covers have each window's icons lit. */
private val litWindows = WeakHashMap<Window, Int>()

/** Whether the player lies over the pages, whose status bar is then its own to colour. */
internal val LocalIsPageCovered = staticCompositionLocalOf<() -> Boolean> { { false } }
