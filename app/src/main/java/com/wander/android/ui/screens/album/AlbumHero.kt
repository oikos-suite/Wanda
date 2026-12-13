package com.wander.android.ui.screens.album

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.HeroConnectedRow
import com.wander.android.ui.components.HeroOverline
import com.wander.android.ui.components.ImmersiveHero
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.theme.heroTitle
import com.wander.android.ui.theme.rememberCoverSeedColor

/**
 * The top of an album or playlist page: the cover, at the size a cover is worth looking at.
 *
 * It began as a 96 dp thumbnail in a card with the title beside it — a list row scaled up and
 * given buttons — then became a centred 260 dp square. It is the full width of the window now,
 * running to the top of it, with the title on a sheet rising over the foot of the artwork. See
 * [ImmersiveHero] for why the caption needs no scrim and why the artist page and the statistics
 * screen open the same way.
 *
 * Playlists use this too. A playlist's cover is a cover, and giving the two pages different
 * headers would say they were different kinds of thing when the only real difference is who chose
 * the running order.
 */
@Composable
internal fun AlbumHero(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    modifier: Modifier = Modifier,
    /** Null when this record's backend cannot publish a link for it. */
    onShare: (() -> Unit)? = null,
    /** Playlists only: already shared through Agro, so the button opens what is shared, not a new share. */
    isShared: Boolean = false,
    /** Playlists only: copy a backend's playlist into a Wanda one. Null when it already is one. */
    onConvert: (() -> Unit)? = null,
    /**
     * Playlists only: save the tracks as an `.m3u8` file. An export, not an offline download, so
     * it wears an export icon rather than the download arrow the rest of the app uses for that.
     */
    onExport: (() -> Unit)? = null,
    /** Downloads every track for offline listening. Null when there is nothing left to download. */
    onDownload: (() -> Unit)? = null,
    @StringRes downloadLabel: Int = R.string.album_download_all,
    /** On the title alone — how the page's collapsing bar tracks it. */
    titleModifier: Modifier = Modifier,
    /** What kind of record this is, shown over the title. */
    @StringRes overline: Int = R.string.hero_overline_album,
    /** Carries the cover in from the card that opened the page; see `sharedArtwork`. */
    sharedKey: String? = null
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ImmersiveHero(
            imageUrl = artworkUrl,
            contentDescription = title,
            aspect = CoverAspect,
            sharedKey = sharedKey,
            glow = rememberCoverSeedColor(artworkUrl) ?: MaterialTheme.colorScheme.primary
        ) {
            HeroOverline(overline)
            Text(
                text = title,
                style = MaterialTheme.typography.heroTitle,
                maxLines = HeroTitleMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = titleModifier
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        HeroConnectedRow(
            actions = albumHeroActions(
                onPlay = onPlay,
                onShuffle = onShuffle,
                onShare = onShare,
                isShared = isShared,
                onConvert = onConvert,
                onDownload = onDownload,
                downloadLabel = downloadLabel,
                onExport = onExport
            )
        )
    }
}

/**
 * Play first, wide and labelled; then shuffle, and only the actions this record has. A share that
 * is already on Agro reads as switched on, the same colour as the artist page's Following.
 */
@Composable
private fun albumHeroActions(
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    onShare: (() -> Unit)?,
    isShared: Boolean,
    onConvert: (() -> Unit)?,
    onDownload: (() -> Unit)?,
    @StringRes downloadLabel: Int,
    onExport: (() -> Unit)?
): List<MenuAction> = listOfNotNull(
    MenuAction(Icons.Rounded.PlayArrow, stringResource(R.string.action_play), ActionEmphasis.PRIMARY, onClick = onPlay),
    MenuAction(Icons.Rounded.Shuffle, stringResource(R.string.action_shuffle), onClick = onShuffle),
    onShare?.let { share ->
        MenuAction(
            icon = if (isShared) Icons.Rounded.CloudDone else Icons.Rounded.Share,
            label = stringResource(if (isShared) R.string.playlist_shared_on_agro else R.string.action_share),
            selected = isShared.takeIf { it },
            onClick = share
        )
    },
    onConvert?.let { convert ->
        MenuAction(Icons.Rounded.LibraryAdd, stringResource(R.string.playlist_convert_action), onClick = convert)
    },
    onDownload?.let { MenuAction(Icons.Rounded.Download, stringResource(downloadLabel), onClick = it) },
    onExport?.let { MenuAction(Icons.Rounded.FileUpload, stringResource(R.string.playlist_export_m3u), onClick = it) }
)

/** Square, like the cover: the title sheet sits below it and only overlaps its foot. */
internal const val CoverAspect = 1f

/** Shared with the page's collapsing bar, which must wrap the title exactly as the hero does. */
internal const val HeroTitleMaxLines = 3
