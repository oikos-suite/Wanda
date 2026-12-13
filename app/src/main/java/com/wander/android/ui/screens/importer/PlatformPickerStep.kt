package com.wander.android.ui.screens.importer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.wander.android.data.importer.PlatformType
import com.wander.android.ui.components.GroupedInnerRadius
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.GroupedOuterRadius

internal val PICKER_PLATFORMS = listOf(
    PlatformType.SPOTIFY,
    PlatformType.DEEZER,
    PlatformType.YOUTUBE,
    PlatformType.APPLE_MUSIC,
    PlatformType.PLAIN_TEXT
)

/**
 * Step 1: the platforms as one group of tiles, two to a row, round only at the group's outer
 * corners. An odd one out takes a whole row at the foot, its badge beside its name.
 */
@Composable
internal fun PlatformPickerStep(onSelect: (PlatformType) -> Unit, modifier: Modifier = Modifier) {
    val count = PICKER_PLATFORMS.size
    val lastSpans = count % 2 == 1
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(GroupedItemGap),
        verticalArrangement = Arrangement.spacedBy(GroupedItemGap),
        modifier = modifier
    ) {
        itemsIndexed(
            PICKER_PLATFORMS,
            key = { _, platform -> platform.name },
            span = { index, _ -> GridItemSpan(if (lastSpans && index == count - 1) 2 else 1) }
        ) { index, platform ->
            PlatformCard(
                platform = platform,
                corners = tileCorners(index, count, lastSpans),
                wide = lastSpans && index == count - 1,
                onClick = { onSelect(platform) }
            )
        }
    }
}

/** Top-start, top-end, bottom-end, bottom-start: round where the tile is a corner of the group. */
private fun tileCorners(index: Int, count: Int, lastSpans: Boolean): List<Dp> {
    val rows = (count + 1) / 2
    val row = index / 2
    val column = index % 2
    val wide = lastSpans && index == count - 1
    val top = row == 0
    val bottom = row == rows - 1
    fun corner(round: Boolean) = if (round) GroupedOuterRadius else GroupedInnerRadius
    return listOf(
        corner(top && (column == 0 || wide)),
        corner(top && (column == 1 || wide)),
        corner(bottom && (column == 1 || wide)),
        corner(bottom && (column == 0 || wide))
    )
}

@Composable
private fun PlatformCard(platform: PlatformType, corners: List<Dp>, wide: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) PRESSED_SCALE else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "platformCardScale"
    )
    // Under the finger every corner rounds off, as the menu's rows do.
    val round by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "platformCardMorph"
    )
    val shape = RoundedCornerShape(
        topStart = lerp(corners[0], GroupedOuterRadius, round),
        topEnd = lerp(corners[1], GroupedOuterRadius, round),
        bottomEnd = lerp(corners[2], GroupedOuterRadius, round),
        bottomStart = lerp(corners[3], GroupedOuterRadius, round)
    )
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (wide) Modifier.height(96.dp) else Modifier.aspectRatio(TILE_ASPECT))
            .scale(scale)
    ) {
        if (wide) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
            ) { PlatformBadge(platform) }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
            ) { PlatformBadge(platform) }
        }
    }
}

/** The platform's mark in a round badge, then its name. */
@Composable
private fun PlatformBadge(platform: PlatformType) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(52.dp).background(MaterialTheme.colorScheme.surfaceContainerHighest, CircleShape)
    ) { PlatformIcon(platform = platform, size = 26.dp, tint = MaterialTheme.colorScheme.primary) }
    Text(
        text = platform.displayName,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center
    )
}

private const val PRESSED_SCALE = 0.98f
private const val TILE_ASPECT = 1.15f
