package com.wander.android.ui.components

import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape

/**
 * A card's artwork rests as a gently rounded square — [MaterialShapes.Square] — rather than a
 * scalloped shape: the deeper cuts (`Cookie4Sided`, `Clover4Leaf`, `Burst`, ...) read as a fun
 * motion in isolation but crop enough of a square cover that the art underneath got hard to make
 * out across a whole shelf of them. Still morphs to a circle while held.
 */
@Composable
internal fun rememberShelfArtworkShape(isPressed: Boolean): Shape {
    return rememberPressMorphShape(
        resting = MaterialShapes.Square,
        pressed = MaterialShapes.Circle,
        isPressed = isPressed
    )
}
