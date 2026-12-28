package com.wander.android.ui.screens.player.face

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.data.model.UnifiedTrack
import com.wander.android.ui.components.rememberPagePull
import com.wander.android.ui.components.scrollingTitle
import com.wander.android.ui.screens.player.TrackTextTransition

/**
 * The song beside its small cover, at the head of the queue and the lyrics. A tap on it, or a pull
 * down, brings the whole cover back. [buttons] stand after it.
 */
@Composable
internal fun FaceHeader(
    faces: PlayerFaces,
    shown: UnifiedTrack,
    shownPosition: Int,
    modifier: Modifier = Modifier,
    buttons: @Composable RowScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .nestedScroll(rememberPagePull(faces))
            // Nothing here scrolls, so all of a drag goes to the pull.
            .scrollable(rememberScrollableState { 0f }, Orientation.Vertical, enabled = faces.isUp)
            .padding(start = CornerCoverInset, end = 16.dp)
    ) {
        TrackTextTransition(
            track = shown,
            playPosition = shownPosition,
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(CornerCoverRadius))
                .clickable(
                    role = Role.Button,
                    enabled = faces.isUp,
                    onClickLabel = stringResource(R.string.player_show_cover)
                ) { faces.show(PlayerFace.COVER) }
                .padding(start = CornerCoverSize + 16.dp)
        ) { track ->
            Column(verticalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.scrollingTitle()
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        buttons()
    }
}
