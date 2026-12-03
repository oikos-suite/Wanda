package com.wander.android.ui.screens.replay

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * How a card looks before anything is on it: the same near-black for every card, one accent the
 * whole card is set in, and where the holographic aurora sits.
 *
 * Fixed colours rather than the wallpaper's, on purpose: the recap is a poster in its own colours,
 * like the ones it answers, and one accent per card on near-black is what makes those read. The
 * accents alternate so each swipe is a clear change.
 */
@Immutable
internal data class ReplayPalette(val accent: Color, val aurora: ReplayAuroraPlace)

/**
 * One card to one palette. Exhaustive like the card renderer, so a new card cannot quietly inherit
 * somebody else's look.
 */
internal fun replayPaletteFor(card: ReplayCard): ReplayPalette = when (card) {
    is ReplayCard.Intro -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Swell)
    is ReplayCard.Minutes -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Crown)
    is ReplayCard.Era -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Halo)
    is ReplayCard.TopArtistReveal -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Halo)
    is ReplayCard.TopArtists -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Halo)
    is ReplayCard.TopSongs -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Corner)
    is ReplayCard.TopSong -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Crown)
    is ReplayCard.Genres -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Corner)
    is ReplayCard.Circle -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Halo)
    is ReplayCard.Receipt -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Crown)
    is ReplayCard.Poster -> ReplayPalette(ReplaySalmon, ReplayAuroraPlace.Swell)
    is ReplayCard.Silence -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Halo)
    is ReplayCard.Outro -> ReplayPalette(ReplayLavender, ReplayAuroraPlace.Corner)
}

// Declared before the scheme that reads them: top-level vals initialise in order.
internal val ReplayInk = Color(0xFF121214)
internal val ReplayPaper = Color(0xFFF7F4EE)
internal val ReplaySalmon = Color(0xFFF58C80)
internal val ReplayLavender = Color(0xFFA99DF8)

/**
 * The story's own dark scheme, so the few Material pieces drawn on it — the outro's buttons, the
 * year picker, the controls, the snackbar — sit in the same colours as the cards.
 */
internal val ReplayColorScheme: ColorScheme = darkColorScheme(
    primary = ReplaySalmon,
    onPrimary = ReplayInk,
    primaryContainer = Color(0xFF4A2622),
    onPrimaryContainer = ReplaySalmon,
    secondary = ReplayLavender,
    onSecondary = ReplayInk,
    secondaryContainer = Color(0xFF2F2A4D),
    onSecondaryContainer = ReplayLavender,
    background = ReplayInk,
    onBackground = ReplayPaper,
    surface = ReplayInk,
    onSurface = ReplayPaper,
    surfaceVariant = Color(0xFF2A2A2E),
    onSurfaceVariant = Color(0xFFC9C6CC),
    surfaceContainerLowest = Color(0xFFF4F1EA),
    surfaceContainerLow = Color(0xFF1B1B1E),
    surfaceContainer = Color(0xFF1F1F23),
    surfaceContainerHigh = Color(0xFF26262A),
    surfaceContainerHighest = Color(0xFF303035),
    inverseSurface = ReplayPaper,
    inverseOnSurface = ReplayInk,
    outline = Color(0xFF5E5C63)
)

/**
 * The colour behind the current card, for the few things drawn *inverted* on it — a badge filled
 * in the accent needs its text cut out in this one.
 */
internal val LocalReplayContainer = compositionLocalOf { Color.Unspecified }

/** Secondary text on a card: the accent, stepped back. */
internal val replayMuted: Color
    @Composable @ReadOnlyComposable
    get() = LocalContentColor.current.copy(alpha = MUTED_ALPHA)


private const val MUTED_ALPHA = 0.74f
