package com.wander.android.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.wander.android.R

/**
 * The settings, as a set of places to go rather than a row of tabs to swipe through.
 *
 * The grouping is unchanged and deliberate — what the app is connected to, then what it does with
 * those connections, then how it looks, then the things you set once. Each group is a destination
 * with a picture and a sentence, so the answer to "where do I turn off scrobbling" is readable from
 * the first screen instead of being behind a swipe.
 *
 * [tone] is the page's own colour in the Oikos design system's settings tones: its tile's icon
 * square on the hub, and the glow at the top of its page. Fixed pastels rather than `colorScheme`
 * roles on purpose — the point is that the pages are told apart at a glance, and seven shades of
 * the wallpaper's primary would not do that. Glyphs on a tone are [ToneInk], legible on every tone
 * in both themes.
 */
internal enum class SettingsCategory(
    @StringRes val label: Int,
    @StringRes val subtitle: Int,
    val icon: ImageVector,
    val tone: Color
) {
    CONNECTIONS(
        label = R.string.settings_category_connections,
        subtitle = R.string.settings_category_sub_navidrome_youtube_music_local_files,
        icon = Icons.Rounded.CloudQueue,
        tone = ToneBlue
    ),
    SYNC(
        label = R.string.settings_category_sync,
        subtitle = R.string.settings_category_sub_devices_library_syncing_what_gets,
        icon = Icons.Rounded.Sync,
        tone = ToneMint
    ),
    APPEARANCE(
        label = R.string.settings_category_look_feel,
        subtitle = R.string.settings_category_sub_change_theme_colours_app,
        icon = Icons.Rounded.Palette,
        tone = ToneViolet
    ),
    PLAYBACK(
        label = R.string.settings_category_playback_storage,
        subtitle = R.string.settings_category_sub_offline_mode_downloads_cache,
        icon = Icons.Rounded.PlayCircle,
        tone = TonePink
    ),
    EXTERNAL(
        label = R.string.settings_category_external,
        subtitle = R.string.settings_category_sub_import_playlists_share_what_are,
        icon = Icons.Rounded.SwapHoriz,
        tone = ToneOrange
    ),
    PRIVACY(
        label = R.string.settings_category_privacy,
        subtitle = R.string.settings_category_sub_incognito_visibility_what_leaves_this,
        icon = Icons.Rounded.Lock,
        tone = ToneLime
    ),
    ABOUT(
        label = R.string.settings_category_about,
        subtitle = R.string.settings_category_sub_version_updates_duplicates_links,
        icon = Icons.Rounded.Info,
        tone = ToneSand
    );

    companion object {
        /** The category a route names, or null when the argument is not one of ours. */
        fun fromRoute(value: String?): SettingsCategory? =
            entries.firstOrNull { it.name.equals(value, ignoreCase = true) }
    }
}

/** Glyphs drawn on a [SettingsCategory.tone]: 7:1 or more on every tone, the same in both themes. */
internal val ToneInk = Color(0xFF1D1A14)

private val ToneBlue = Color(0xFF8EC5E8)
private val ToneMint = Color(0xFF9FD3C7)
private val ToneViolet = Color(0xFFB39DDB)
private val TonePink = Color(0xFFE8A0B4)
private val ToneOrange = Color(0xFFF2A679)
private val ToneLime = Color(0xFFC5D98F)
private val ToneSand = Color(0xFFCFC5B4)
