package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.data.sources.agro.AgroProfile
import com.wander.android.ui.components.CuteAvatar
import com.wander.android.ui.components.FACE_ARTWORK_CORNER
import com.wander.android.ui.components.PersonShape
import com.wander.android.ui.components.avatarGradient
import com.wander.android.ui.components.personFaceKey
import com.wander.android.ui.components.sharedArtwork
import com.wander.android.ui.components.sheetGlow
import com.wander.android.ui.theme.profileName

/**
 * The top of somebody's page: their face, their name at a size that is unmistakably the subject,
 * and what they wrote about themselves.
 *
 * Left-aligned, like every other page in the app, rather than centred under a gradient banner. The
 * colour that banner carried survives as the soft glow the menus carry, in the avatar's colour, so
 * two people's pages still differ from each other exactly as much as their avatars do. It starts
 * [glowRise] above the hero, under the page's top bar, and scrolls away with it.
 */
@Composable
internal fun ProfileHero(
    profile: AgroProfile,
    glowRise: Dp,
    /** On the name alone — how the page's collapsing bar tracks it. */
    titleModifier: Modifier = Modifier
) {
    val tint = remember(profile.username) { avatarGradient(profile.username).first }
    val rise = with(LocalDensity.current) { glowRise.toPx() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .sheetGlow(MaterialTheme.colorScheme.background, tint, RectangleShape) { -rise }
            .padding(start = 24.dp, end = 24.dp, top = 8.dp)
    ) {
        CuteAvatar(
            seed = profile.username,
            avatarUrl = profile.avatarUrl,
            size = 120.dp,
            shape = PersonShape,
            modifier = Modifier.sharedArtwork(personFaceKey(profile.username), FACE_ARTWORK_CORNER, FACE_ARTWORK_CORNER)
        )
        Text(
            text = profile.name,
            style = MaterialTheme.typography.profileName,
            maxLines = ProfileNameMaxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 20.dp).then(titleModifier)
        )
        Text(
            text = "@" + profile.username,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp)
        )
        if (!profile.bio.isNullOrBlank()) {
            Text(
                text = profile.bio,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

/** Shared with the page's collapsing bar, which must wrap the name exactly as the hero does. */
internal const val ProfileNameMaxLines = 2
