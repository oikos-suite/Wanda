package com.wander.android.ui.screens.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.Artwork
import com.wander.android.ui.components.FACE_ARTWORK_CORNER
import com.wander.android.ui.components.HERO_ARTWORK_CORNER
import com.wander.android.ui.components.PersonShape
import com.wander.android.ui.components.SkeletonBox
import com.wander.android.ui.components.SkeletonLine
import com.wander.android.ui.components.artistFaceKey
import com.wander.android.ui.components.rememberPressScale
import com.wander.android.ui.components.sharedArtwork

/**
 * An artist followed, as a cookie-shaped face with a "New" pill on its corner while
 * they have a release you have not opened.
 */
@Composable
internal fun FollowedArtistCard(followed: FollowedArtist, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    val scale by rememberPressScale(interactionSource, label = "followedArtistPress")
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            .clickable(role = Role.Button, interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Box(modifier = Modifier.size(PortraitSize)) {
            Artwork(
                url = followed.artist.imageUrl,
                contentDescription = followed.artist.name,
                sizeDp = PortraitSize,
                shape = PersonShape,
                // Opening the artist carries the portrait up into the page's hero.
                modifier = Modifier
                    .sharedArtwork(
                        artistFaceKey(followed.artist.name).takeIf { !followed.artist.imageUrl.isNullOrBlank() },
                        FACE_ARTWORK_CORNER,
                        HERO_ARTWORK_CORNER
                    )
                    .size(PortraitSize)
            )
            if (followed.fresh) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 4.dp, end = 2.dp).height(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                        Text(
                            text = stringResource(R.string.library_followed_new),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Text(
            text = followed.artist.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** Where a followed artist's face and name will be, while the list loads. */
@Composable
internal fun FollowedArtistSkeleton() {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        SkeletonBox(Modifier.size(PortraitSize), shape = PersonShape)
        SkeletonLine(widthFraction = 0.6f, height = 12.dp, modifier = Modifier.padding(top = 8.dp))
    }
}

private val PortraitSize = 100.dp
