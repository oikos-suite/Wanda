package com.wander.android.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurLinear
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.MotionPhotosOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.GroupedCard
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.rememberGlass
import com.wander.android.ui.theme.WanderTheme

/** The settings hub itself, as the Settings tab shows it, with frosted glass on. */
@Composable
internal fun SettingsHubShotPage(dark: Boolean) = ShotFrame(dark) {
    SettingsScreen(contentPadding = ShotInsets, onBack = {}, onOpenCategory = { _, _ -> })
}

/**
 * The Look and feel page in its real frame and rows, with frosted glass on. The rows are the page's
 * own, in its order, but stand-ins: the real page needs the settings ViewModel.
 */
@Composable
internal fun SettingsPageShotPage(dark: Boolean) = ShotFrame(dark) {
    SettingsPageFrame(
        title = stringResource(R.string.settings_category_look_feel),
        contentPadding = ShotInsets,
        onBack = {}
    ) {
        item(key = "home") {
            ShotSection(R.string.settings_section_home) {
                listOf {
                    SettingsRow(
                        title = stringResource(R.string.settings_customize_home),
                        subtitle = stringResource(R.string.settings_customize_home_sub),
                        onClick = {},
                        icon = Icons.Rounded.Dashboard
                    )
                }
            }
        }
        item(key = "colours") { ShotSection(R.string.settings_section_colours, ColourRows) }
        item(key = "motion") { ShotSection(R.string.settings_section_motion_effects, MotionRows) }
        item(key = "now_playing") { ShotSection(R.string.settings_section_now_playing, NowPlayingRows) }
    }
}

@Composable
internal fun ShotFrame(dark: Boolean, content: @Composable () -> Unit) {
    WanderTheme(dynamicColor = false, darkTheme = dark) {
        CompositionLocalProvider(LocalGlass provides rememberGlass(enabled = true)) {
            // The shell's own ground, which the pages leave to it.
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) { content() }
        }
    }
}

@Composable
private fun ShotSection(title: Int, rows: @Composable () -> List<@Composable () -> Unit>) {
    Column {
        SettingsSection(stringResource(title))
        GroupedCard(items = rows())
    }
}

@Composable
private fun ShotSection(title: Int, toggles: List<ShotSwitch>) = ShotSection(title) {
    toggles.map<ShotSwitch, @Composable () -> Unit> { toggle -> { ShotToggle(toggle) } }
}

/** One switch row of the page: its title, its summary, its glyph and how it starts. */
private class ShotSwitch(val title: Int, val subtitle: Int, val icon: ImageVector, val on: Boolean)

private val ColourRows = listOf(
    ShotSwitch(
        R.string.settings_match_system_colours,
        R.string.settings_use_wallpaper_palette_android_12,
        Icons.Rounded.Palette,
        on = true
    ),
    ShotSwitch(
        R.string.settings_dynamic_cover_art_theme,
        R.string.settings_subtly_tint_app_colours_from,
        Icons.Rounded.AutoAwesome,
        on = true
    ),
    ShotSwitch(
        R.string.settings_glass,
        R.string.settings_glass_subtitle,
        Icons.Rounded.BlurLinear,
        on = true
    ),
    ShotSwitch(
        R.string.settings_true_black,
        R.string.settings_unlit_pixels_oled_screens_use,
        Icons.Rounded.Contrast,
        on = false
    )
)

private val MotionRows = listOf(
    ShotSwitch(
        R.string.settings_reduce_motion,
        R.string.settings_reduce_motion_sub,
        Icons.Rounded.MotionPhotosOff,
        on = false
    ),
    ShotSwitch(
        R.string.settings_back_blur,
        R.string.settings_back_blur_subtitle,
        Icons.Rounded.BlurOn,
        on = true
    )
)

private val NowPlayingRows = listOf(
    ShotSwitch(
        R.string.settings_immersive_player,
        R.string.settings_cover_art_fills_screen_edge,
        Icons.Rounded.FullscreenExit,
        on = true
    ),
    ShotSwitch(
        R.string.settings_letter_letter_lyrics,
        R.string.settings_sweep_active_word_one_letter,
        Icons.Rounded.Subtitles,
        on = false
    )
)

/** A switch row that flips when tapped, as on the phone. */
@Composable
private fun ShotToggle(toggle: ShotSwitch) {
    var checked by remember { mutableStateOf(toggle.on) }
    SettingsToggle(
        title = stringResource(toggle.title),
        subtitle = stringResource(toggle.subtitle),
        checked = checked,
        onCheckedChange = { checked = it },
        icon = toggle.icon
    )
}

/** A status bar's height over the bar, and room under the list for the dock, as in the shell. */
internal val ShotInsets = PaddingValues(top = 32.dp, bottom = 96.dp)
