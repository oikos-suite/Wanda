package com.wander.android.ui.components

import androidx.compose.material3.MaterialShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle

/**
 * A row's small cover rests as a gently rounded square, [MaterialShapes.Square], rather than a
 * scalloped shape: the deeper cuts (`Cookie4Sided`, `Clover4Leaf`, `Burst`, ...) read as a fun
 * motion in isolation but crop enough of a square cover that the art underneath got hard to make
 * out across a whole list of them. Still morphs to a circle while held.
 */
@Composable
internal fun rememberShelfArtworkShape(isPressed: Boolean): Shape = rememberPressMorphShape(
    resting = MaterialShapes.Square,
    pressed = MaterialShapes.Circle,
    isPressed = isPressed
)

/** The same for a card's large cover, whose corners cut less into the picture: [CARD_ARTWORK_CORNER] of its side. */
@Composable
internal fun rememberCardArtworkShape(isPressed: Boolean): Shape = rememberPressMorphShape(
    resting = CardSquare,
    pressed = MaterialShapes.Circle,
    isPressed = isPressed
)

private val CardSquare = RoundedPolygon.rectangle(
    width = 1f,
    height = 1f,
    rounding = CornerRounding(CARD_ARTWORK_CORNER),
    centerX = 0.5f,
    centerY = 0.5f
)
