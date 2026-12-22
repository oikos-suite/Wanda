package com.wander.android.ui.screens.player.lyrics

import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/** Whether the controls at the foot are out. They leave the words alone soon after the last touch. */
@Stable
internal class BarPresence {
    var isOut by mutableStateOf(true)
        private set
    private var touches by mutableIntStateOf(0)

    fun stir() {
        isOut = true
        touches++
    }

    /** [stays] while there is a reason for them: a pause, the timing being set, a screen reader. */
    @Composable
    fun Rest(stays: Boolean) {
        val patience = LocalAccessibilityManager.current
        val context = LocalContext.current
        LaunchedEffect(touches, stays) {
            isOut = true
            // Explored by touch, a control that isn't there can't be found again.
            val explored = context.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled
            if (stays || explored == true) return@LaunchedEffect
            val wait = patience?.calculateRecommendedTimeoutMillis(LEAVES_AFTER_MS, containsControls = true)
            delay(wait ?: LEAVES_AFTER_MS)
            isOut = false
        }
    }

    private companion object {
        const val LEAVES_AFTER_MS = 2_600L
    }
}

/** Calls the bar back on any touch, and leaves the touch to whatever it was meant for. */
internal fun Modifier.stirs(bar: BarPresence): Modifier = pointerInput(bar) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial)
            bar.stir()
        }
    }
}
