package com.wander.android.ui.screens.stats

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.repository.TopSong
import com.wander.android.data.sources.agro.StatsPeriod
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.HeroOverline
import com.wander.android.ui.components.HeroSheetOverlap
import com.wander.android.ui.components.HeroSheetShape
import com.wander.android.ui.components.RoundBackButton
import com.wander.android.ui.components.riseBy
import com.wander.android.ui.theme.heroTitle

/**
 * The top of the statistics screen: the one song the window was mostly about, full-bleed, with its
 * name on a sheet that rises over the foot of the cover rather than printed on top of it — text on
 * artwork is only legible for the artwork it was tuned against.
 *
 * [topSong] is null before anything has been played in the window, and then this is a plain
 * heading: an empty cover with "Top song" under it would be a promise the screen cannot keep.
 */
@Composable
internal fun StatsHero(
    topSong: TopSong?,
    controls: StatsHeroControls,
    onBack: () -> Unit,
    topInset: PaddingValues
) {
    if (topSong == null) {
        Column {
            HeroControls(controls, onBack, topInset)
            Text(
                text = stringResource(R.string.common_listening),
                style = MaterialTheme.typography.heroTitle,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 16.dp)
            )
            Text(
                text = stringResource(R.string.stats_nothing_played_period_yet),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 6.dp)
            )
        }
        return
    }

    Column {
        Box(modifier = Modifier.fillMaxWidth().height(ArtHeight)) {
            Artwork(
                url = topSong.artworkUrl,
                contentDescription = topSong.title,
                sizeDp = ArtHeight,
                shape = RectangleShape,
                modifier = Modifier.fillMaxWidth().height(ArtHeight)
            )
            HeroControls(controls, onBack, topInset)
        }
        Surface(
            shape = HeroSheetShape,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().riseBy(HeroSheetOverlap)
        ) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                HeroOverline(R.string.stats_top_song)
                Text(
                    text = topSong.title,
                    style = MaterialTheme.typography.heroTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (topSong.artist.isNotBlank()) {
                    Text(
                        text = topSong.artist,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

/** What the hero's stepper pages through, and how: see [StatsPeriodStepper]. */
internal class StatsHeroControls(
    val period: StatsPeriod,
    val onPeriod: (StatsPeriod) -> Unit,
    val pageable: Boolean,
    val isLatest: Boolean,
    val onEarlier: () -> Unit,
    val onLater: () -> Unit
)

@Composable
private fun HeroControls(controls: StatsHeroControls, onBack: () -> Unit, topInset: PaddingValues) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(topInset)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp)
    ) {
        RoundBackButton(onClick = onBack)
        StatsPeriodStepper(
            period = controls.period,
            onPeriod = controls.onPeriod,
            pageable = controls.pageable,
            isLatest = controls.isLatest,
            onEarlier = controls.onEarlier,
            onLater = controls.onLater
        )
    }
}

private val ArtHeight = 340.dp
