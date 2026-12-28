package com.wander.android.ui.screens.player.lyrics

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.LyricsSyncType
import com.wander.android.ui.screens.player.LyricsOffsetControl
import com.wander.android.ui.screens.player.SyncTypeLabel
import com.wander.android.ui.screens.player.SyncedStaticToggle

/** Brings out [LyricsTuning]. */
@Composable
internal fun TuneButton(reading: LyricsReading, modifier: Modifier = Modifier) {
    IconToggleButton(checked = reading.isTuning, onCheckedChange = { reading.isTuning = it }, modifier = modifier) {
        Icon(Icons.Rounded.Tune, stringResource(R.string.lyrics_tune))
    }
}

/** How the timed words are read, at the foot of their page: following the song, and how closely. */
@Composable
internal fun LyricsTuning(
    reading: LyricsReading,
    syncType: LyricsSyncType,
    clock: LyricsClock,
    modifier: Modifier = Modifier
) {
    val motion = MaterialTheme.motionScheme
    AnimatedVisibility(
        visible = reading.isTuning,
        enter = fadeIn(motion.defaultEffectsSpec()) + slideInVertically(motion.defaultSpatialSpec()) { it / RISE },
        exit = fadeOut(motion.fastEffectsSpec()) + slideOutVertically(motion.fastSpatialSpec()) { it / RISE },
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)
        ) {
            SyncTypeLabel(syncType)
            SyncedStaticToggle(showStatic = reading.isStatic, onSelect = { reading.isStatic = it })
            LyricsOffsetControl(clock.offsetMs, enabled = !reading.isStatic, onAdjust = clock.onAdjustOffset)
        }
    }
}

/** It rises by this part of its height as it appears. */
private const val RISE = 4
