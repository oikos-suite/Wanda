package com.wander.android.ui.components

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/**
 * No dim and no window animation: the scrim and every movement of a [LivingSheet] are drawn by its
 * stage, on the theme's springs, and a platform dim on top would only darken them twice.
 */
@Composable
internal fun BareWindow() {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window
    SideEffect {
        window?.setDimAmount(0f)
        window?.setWindowAnimations(0)
    }
}

/**
 * Where a [LivingSheet]'s window sits on screen, since rows report their covers in screen pixels.
 * Known once the window has been laid out, which the cover waits for before it leaves its row.
 */
internal class StageOrigin {
    var at: Offset? by mutableStateOf(null)
}

/** Records in [origin] where this, the sheet's stage in [view]'s window, sits on screen. */
internal fun Modifier.stageOrigin(origin: StageOrigin, view: View): Modifier = onGloballyPositioned { placed ->
    val window = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
    origin.at = placed.positionInWindow() + Offset(window[0].toFloat(), window[1].toFloat())
}
