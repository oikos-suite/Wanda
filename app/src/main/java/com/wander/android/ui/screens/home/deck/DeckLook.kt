package com.wander.android.ui.screens.home.deck

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.wander.android.ui.screens.settings.ToneInk
import com.wander.android.ui.theme.rememberCoverSeedColor

/** A card's colours: its ground, what is written on it, and its button. */
@Immutable
internal data class DeckLook(
    val ground: Color,
    val ink: Color,
    val action: Color,
    val onAction: Color
)

/**
 * Cards made of a cover take their colours from it; the lead shelf wears the theme's; a jam and the
 * Replay keep one tone each, the same in light and dark, so they are known at a glance.
 */
@Composable
internal fun rememberDeckLook(card: HomeCard): DeckLook = when (card) {
    is HomeCard.Resume -> coverLook(card.artworkUrl)
    is HomeCard.NewAlbum -> coverLook(card.album.artworkUrl)
    is HomeCard.Picks -> MaterialTheme.colorScheme.run {
        DeckLook(primaryContainer, onPrimaryContainer, primary, onPrimary)
    }
    is HomeCard.LiveJam -> DeckLook(JamLilac, ToneInk, ToneInk, JamLilac)
    is HomeCard.Replay -> DeckLook(ReplayGold, ToneInk, ToneInk, ReplayGold)
}

@Composable
private fun coverLook(url: String?): DeckLook {
    val seed = rememberCoverSeedColor(url) ?: MaterialTheme.colorScheme.secondary
    return remember(seed) {
        val shade = lerp(seed, Color.Black, SHADE)
        DeckLook(ground = shade, ink = Color.White, action = lerp(seed, Color.White, TINT), onAction = shade)
    }
}

private val JamLilac = Color(0xFFCDB8EC)
internal val JamLilacDeep = Color(0xFFBBA3E0)
private val ReplayGold = Color(0xFFE6C77A)
internal val ReplayGoldDeep = Color(0xFFB8923A)

private const val SHADE = 0.72f
private const val TINT = 0.78f
