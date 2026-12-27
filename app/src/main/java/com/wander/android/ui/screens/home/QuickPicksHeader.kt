package com.wander.android.ui.screens.home

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R

/** The lead shelf's name, with a button that starts it from its first song. */
@Composable
internal fun QuickPicksHeader(title: String, onPlay: () -> Unit) {
    // The customizer draws live shelves; its frame has buttons of its own.
    val isEditing = LocalHomeEditing.current
    SectionTitle(
        text = title,
        action = {
            if (!isEditing) {
                FilledIconButton(
                    onClick = onPlay,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(PlaySize)
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.common_play_all),
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    )
}

private val PlaySize = 32.dp
