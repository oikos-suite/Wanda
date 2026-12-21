package com.wander.android.ui.navigation

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import com.wander.android.ui.components.GestureFilm

/**
 * Films a back swipe from the left edge as the system reports one, a step a frame, held a moment
 * and then let go.
 */
internal fun GestureFilm.swipeBack(activity: ComponentActivity) {
    val back = activity.onBackPressedDispatcher
    val y = activity.window.decorView.height * 0.4f
    back.dispatchOnBackStarted(BackEventCompat(0f, y, 0f, BackEventCompat.EDGE_LEFT))
    for (step in 1..STEPS) {
        val progress = step / STEPS.toFloat() * REACH
        back.dispatchOnBackProgressed(BackEventCompat(progress * WIDTH_PX, y, progress, BackEventCompat.EDGE_LEFT))
        frame()
    }
    frame(HELD)
    back.onBackPressed()
}

private const val STEPS = 20
private const val HELD = 10

/** How far through the back the finger goes before letting go. */
private const val REACH = 0.55f
private const val WIDTH_PX = 1080f
