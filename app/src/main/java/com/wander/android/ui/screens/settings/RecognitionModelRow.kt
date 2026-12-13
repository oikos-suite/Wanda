package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.audio.fingerprint.EmbeddingModelManager
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.RoundBadge

/**
 * The neural recognition model, while it is not there yet: downloaded on demand, not shipped in
 * the app. Its own card because it is a one-time ~34 MB fetch that unlocks recognition, not a
 * per-track measurement. Once downloaded and checked it has nothing left to say and the page drops
 * it; re-checking it moves to the "when to measure" menu.
 */
@Composable
internal fun RecognitionModelRow(state: EmbeddingModelManager.State, onDownload: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RoundBadge(Icons.Rounded.GraphicEq, size = 36.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_recognition_model),
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = modelLine(state),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
            if (state is EmbeddingModelManager.State.Downloading) {
                LinearWavyProgressIndicator(
                    progress = { state.fraction },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            } else {
                PillButton(
                    text = stringResource(
                        if (state is EmbeddingModelManager.State.Failed) {
                            R.string.fp_model_retry_download
                        } else {
                            R.string.fp_model_download
                        }
                    ),
                    onClick = onDownload,
                    icon = Icons.Rounded.Download,
                    emphasis = ActionEmphasis.PRIMARY,
                    modifier = Modifier.padding(start = 50.dp, top = 10.dp)
                )
            }
        }
    }
}

@Composable
private fun modelLine(state: EmbeddingModelManager.State): String = when (state) {
    is EmbeddingModelManager.State.Downloading ->
        stringResource(R.string.fp_model_downloading, (state.fraction * PERCENT).toInt())
    is EmbeddingModelManager.State.Failed -> state.message
    else -> stringResource(R.string.fp_model_absent, EmbeddingModelManager.APPROX_MB)
}

private const val PERCENT = 100
