package com.wander.android.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * A detail page's actions under its title, as the long-press menu's connected group: one row, the
 * first action (play) wide and labelled, the others icon segments beside it. The album, playlist
 * and artist pages all open on it, and so does a person's profile, which ends the row on [trailing].
 *
 * It used to be two rows of tall stadiums, 104 dp and 80 dp, which pushed the first song below the
 * fold on most phones; one 64 dp row says the same and lets the list start right under it.
 */
@Composable
internal fun HeroConnectedRow(
    actions: List<MenuAction>,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    ConnectedGroup(
        actions = actions,
        size = ConnectedSize.HERO,
        weights = actions.mapIndexed { index, _ -> if (index == 0) HERO_PRIMARY_WEIGHT else 1f },
        // Only the wide one has room for its word; the rest read their labels aloud.
        text = { action -> if (action === actions.first()) action.label else "" },
        modifier = modifier.fillMaxWidth().padding(horizontal = HeroRowInset).padding(top = HeroRowTop),
        trailing = trailing
    )
}

/** [HeroConnectedRow] before its page has loaded: [count] segments, the first one wide. */
@Composable
internal fun HeroConnectedSkeleton(count: Int, modifier: Modifier = Modifier) {
    val outer = ConnectedSize.HERO.outerCorner
    Row(
        horizontalArrangement = Arrangement.spacedBy(ConnectedGap),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = HeroRowInset)
            .padding(top = HeroRowTop)
            .height(ConnectedSize.HERO.height)
    ) {
        repeat(count) { index ->
            val start = if (index == 0) outer else SkeletonInnerCorner
            val end = if (index == count - 1) outer else SkeletonInnerCorner
            SkeletonBox(
                modifier = Modifier.weight(if (index == 0) HERO_PRIMARY_WEIGHT else 1f).fillMaxHeight(),
                shape = RoundedCornerShape(topStart = start, bottomStart = start, topEnd = end, bottomEnd = end)
            )
        }
    }
}

/** The same 16 dp inset as the song list below, so the row and the list line up. */
private val HeroRowInset = 16.dp
private val HeroRowTop = 20.dp
private val SkeletonInnerCorner = 8.dp

/** The labelled first action's share of the row against 1 for each icon segment. */
private const val HERO_PRIMARY_WEIGHT = 2.2f
