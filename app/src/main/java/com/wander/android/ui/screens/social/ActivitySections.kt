package com.wander.android.ui.screens.social

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wander.android.R
import com.wander.android.data.sources.agro.AgroArtistRelease
import com.wander.android.ui.components.SectionOverline

/**
 * The feed sorted by kind, each kind a block of grouped rows under its overline: what was shared
 * with you first, then releases, then the circle. Newest first inside each block, as the feed is.
 */
internal fun LazyListScope.activitySections(
    visible: List<ActivityItem>,
    showInvites: Boolean,
    resolving: String?,
    invites: @Composable () -> Unit,
    onOpenThread: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onOpenArtist: (artist: String, artistId: String?) -> Unit,
    onPlayRelease: (AgroArtistRelease) -> Unit
) {
    val shared = visible.filterIsInstance<ActivityItem.Shared>()
    val releases = visible.filterIsInstance<ActivityItem.Release>()
    val circle = visible.filterIsInstance<ActivityItem.Milestone>()

    if (shared.isNotEmpty() || showInvites) overline("shared", R.string.activity_section_shared)
    // Being asked into a blend is something shared with you, so it sits with the drops.
    if (showInvites) item(key = "blend_invites") { invites() }
    shared.forEachIndexed { index, item ->
        item(key = "s_" + item.drop.id) {
            Box(Modifier.animateItem()) {
                SharedWithMeRow(item, index, shared.size, onOpen = { onOpenThread(item.drop.fromUser) })
            }
        }
    }

    if (releases.isNotEmpty()) overline("releases", R.string.activity_section_releases)
    releases.forEachIndexed { index, item ->
        item(key = "r_" + item.release.recordingId) {
            val artist = item.release.artist
            Box(Modifier.animateItem()) {
                ReleaseRow(
                    item = item,
                    index = index,
                    count = releases.size,
                    resolving = resolving == item.release.recordingId,
                    onOpen = artist.takeIf { it.isNotBlank() }?.let {
                        { onOpenArtist(artist, item.release.artistId.takeIf(String::isNotBlank)) }
                    },
                    onPlay = { onPlayRelease(item.release) }
                )
            }
        }
    }

    if (circle.isNotEmpty()) overline("circle", R.string.activity_section_circle)
    circle.forEachIndexed { index, item ->
        item(key = item.key) { FeedItemCard(item.item, index, circle.size, onOpenProfile, Modifier.animateItem()) }
    }
}

private fun LazyListScope.overline(key: String, @StringRes title: Int) {
    item(key = "overline_$key") { SectionOverline(stringResource(title), Modifier.animateItem()) }
}
