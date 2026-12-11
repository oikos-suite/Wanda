package com.wander.android.ui.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp

/**
 * A row's or a card's cover as it looks at rest, for the menu's flight to leave from and land on:
 * the same picture in the same [shape], at whatever size the flight has reached. [sizeDp] is the
 * size the row draws it at, so the picture is the one already loaded for the row.
 */
@Composable
internal fun CoverFace(url: String?, sizeDp: Dp, shape: Shape = rememberShelfArtworkShape(isPressed = false)) {
    Artwork(url = url, contentDescription = null, sizeDp = sizeDp, shape = shape, modifier = Modifier.fillMaxSize())
}
