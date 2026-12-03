package com.wander.android.ui.screens.replay

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wander.android.ui.theme.fontProvider

/**
 * The story's own type, in the editorial register of the recaps it is modelled on: a heavy
 * grotesque for headlines and big numbers, a monospace for the small letter-spaced labels above
 * them. Both are open fonts fetched through the same downloadable-fonts provider as the app's own,
 * so nothing is bundled; until they arrive, or without Play services, the platform fallback draws.
 */
private val Bricolage = GoogleFont("Bricolage Grotesque")
private val GeistMono = GoogleFont("Geist Mono")

internal val ReplayDisplayFamily = FontFamily(
    Font(googleFont = Bricolage, fontProvider = fontProvider, weight = FontWeight.Bold),
    Font(googleFont = Bricolage, fontProvider = fontProvider, weight = FontWeight.ExtraBold)
)

internal val ReplayMonoFamily = FontFamily(
    Font(googleFont = GeistMono, fontProvider = fontProvider, weight = FontWeight.Medium),
    Font(googleFont = GeistMono, fontProvider = fontProvider, weight = FontWeight.Bold)
)

/** Card headlines: big, tight, left-aligned. */
internal val ReplayHeadline = TextStyle(
    fontFamily = ReplayDisplayFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = 44.sp,
    lineHeight = 46.sp,
    letterSpacing = (-0.02).em
)

/** The biggest number on a card. */
internal val ReplayBigNumber = ReplayHeadline.copy(fontSize = 88.sp, lineHeight = 88.sp, letterSpacing = (-0.04).em)

/** The small label above a headline: monospace capitals, spaced out. */
internal val ReplayKicker = TextStyle(
    fontFamily = ReplayMonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.18.em
)
