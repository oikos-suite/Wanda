package com.wander.android.ui.screens.replay

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wander.android.R

/** « Ton époque »: the decades the year's top songs came from, and the year in the middle. */
@Composable
internal fun ReplayEraCard(card: ReplayCard.Era) {
    val top = card.decades.maxBy { it.value }
    val most = top.value.coerceAtLeast(1L)
    ReplayCardFrame(
        kicker = stringResource(R.string.replay_era_kicker),
        headline = stringResource(R.string.replay_era_headline, top.name)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RowGap)
        ) {
            card.decades.forEachIndexed { index, decade ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.replay_era_decade, decade.name),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.width(LabelWidth)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(decade.value.toFloat() / most * rememberBarGrowth(index))
                            .height(BarHeight)
                            .clip(CircleShape)
                            .background(LocalContentColor.current.copy(alpha = if (decade == top) 1f else QUIET))
                    )
                }
            }
            Text(
                text = stringResource(R.string.replay_era_median, card.medianYear),
                style = MaterialTheme.typography.titleMedium,
                color = replayMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private val LabelWidth = 112.dp
private val BarHeight = 20.dp
private const val QUIET = 0.4f
