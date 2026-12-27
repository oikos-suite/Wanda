package com.wander.android.ui.screens.player.lyrics

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import com.wander.android.ui.theme.LocalDarkTheme

/**
 * White status bar icons over the light the lyrics are read in, which is dark in the light theme
 * too. They are the theme's own again as soon as the player is less than wholly [shown].
 */
@Composable
internal fun LitStatusBar(isLit: Boolean, shown: () -> Float) {
    val window = LocalActivity.current?.window ?: return
    val isOpen by remember(shown) { derivedStateOf { shown() >= 1f } }
    if (LocalDarkTheme.current || !isLit || !isOpen) return
    DisposableEffect(window) {
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        bars.isAppearanceLightStatusBars = false
        onDispose { bars.isAppearanceLightStatusBars = true }
    }
}
