package com.wander.android.ui.screens.player.lyrics

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.data.model.LyricLine
import com.wander.android.ui.screens.player.formatTime

/** While the lines are dragged: when the one in the middle is sung, which letting go plays from. */
@Composable
internal fun PickedMoment(
    roll: LyricsRoll,
    lines: List<LyricLine>,
    loose: State<Float>,
    modifier: Modifier = Modifier
) {
    val isThere by remember(loose) { derivedStateOf { loose.value > 0f } }
    if (!isThere) return
    val line = lines.getOrNull(roll.line) ?: return
    Box(contentAlignment = Alignment.CenterEnd, modifier = modifier.fillMaxWidth().padding(end = 20.dp)) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.graphicsLayer {
                alpha = loose.value
                val scale = 0.8f + 0.2f * loose.value
                scaleX = scale
                scaleY = scale
            }
        ) {
            Text(
                text = formatTime(line.timestampMs),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
            )
        }
    }
}
