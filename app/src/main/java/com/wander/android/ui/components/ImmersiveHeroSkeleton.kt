package com.wander.android.ui.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

/** [ImmersiveHero] before its page has loaded, so nothing moves when the real one replaces it. */
@Composable
internal fun ImmersiveHeroSkeleton(modifier: Modifier = Modifier, aspect: Float = HERO_ASPECT) {
    ImmersiveHero(
        aspect = aspect,
        picture = { SkeletonBox(modifier = it, shape = RectangleShape) },
        modifier = modifier
    ) {
        Spacer(Modifier.height(8.dp))
        SkeletonLine(widthFraction = 0.7f, height = 34.dp)
        Spacer(Modifier.height(12.dp))
        SkeletonLine(widthFraction = 0.45f, height = 15.dp)
    }
}
