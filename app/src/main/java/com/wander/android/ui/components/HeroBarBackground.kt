package com.wander.android.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/**
 * The bar's own surface, arriving with the title. On glass (see `LocalGlass`) the page shows
 * through it blurred, with a hairline at its foot where the solid bar had its edge for free.
 */
@Composable
internal fun HeroBarBackground(titleState: CollapsingTitleState, modifier: Modifier) {
    val fill = MaterialTheme.colorScheme.surfaceContainer
    val pageGlass = titleState.glass
    if (pageGlass == null) {
        Box(modifier.graphicsLayer { alpha = titleState.fraction }.background(fill))
        return
    }
    val edge = glassEdgeColor()
    Box(
        modifier
            .glass(pageGlass, fill) { titleState.fraction }
            .drawBehind {
                val line = 1.dp.toPx()
                drawRect(edge, Offset(0f, size.height - line), Size(size.width, line), alpha = titleState.fraction)
            }
    )
}
