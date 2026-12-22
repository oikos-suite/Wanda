package com.wander.android.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.GroupedInnerRadius
import com.wander.android.ui.components.GroupedItemGap
import com.wander.android.ui.components.GroupedOuterRadius
import com.wander.android.ui.components.SkeletonBox

/**
 * The report's shape before its figures arrive: the summary card, its two fact rows and the first
 * chart, at their real sizes and corners. It sits exactly where they will, so when the report lands
 * the blocks come up out of their own outlines rather than out of a spinner in the middle.
 */
@Composable
internal fun StatsSkeleton(modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(GroupedItemGap),
        modifier = modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)
    ) {
        SkeletonBox(
            shape = RoundedCornerShape(
                topStart = GroupedOuterRadius,
                topEnd = GroupedOuterRadius,
                bottomStart = GroupedInnerRadius,
                bottomEnd = GroupedInnerRadius
            ),
            modifier = Modifier.fillMaxWidth().height(SummaryHeight)
        )
        SkeletonBox(
            shape = RoundedCornerShape(GroupedInnerRadius),
            modifier = Modifier.fillMaxWidth().height(FactHeight)
        )
        SkeletonBox(
            shape = RoundedCornerShape(
                topStart = GroupedInnerRadius,
                topEnd = GroupedInnerRadius,
                bottomStart = GroupedOuterRadius,
                bottomEnd = GroupedOuterRadius
            ),
            modifier = Modifier.fillMaxWidth().height(FactHeight)
        )
        SkeletonBox(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(ChartHeight)
        )
    }
}

private val SummaryHeight = 132.dp
private val FactHeight = 64.dp
private val ChartHeight = 200.dp
