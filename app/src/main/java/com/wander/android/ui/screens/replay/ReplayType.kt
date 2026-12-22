package com.wander.android.ui.screens.replay

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.theme.variableFont

// The story's own type, in the register of the recaps it answers: a wide, very heavy grotesque
// for headlines and big numbers, a plain grotesque for the sentences under them, and a monospace
// for the receipt. All open fonts (OFL), carried in the APK as Latin subsets with just the weights
// used here, so a recap looks the same offline and without Play services.

internal val ReplayDisplayFamily = FontFamily(
    variableFont(R.font.unbounded, FontWeight.Bold),
    variableFont(R.font.unbounded, FontWeight.Black)
)

internal val ReplayTextFamily = FontFamily(
    variableFont(R.font.bricolage_grotesque, FontWeight.Medium),
    variableFont(R.font.bricolage_grotesque, FontWeight.Bold),
    variableFont(R.font.bricolage_grotesque, FontWeight.ExtraBold)
)

internal val ReplayMonoFamily = FontFamily(
    variableFont(R.font.geist_mono, FontWeight.Medium),
    variableFont(R.font.geist_mono, FontWeight.Bold)
)

/** Card headlines: wide, heavy, centred. */
internal val ReplayHeadline = TextStyle(
    fontFamily = ReplayDisplayFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 26.sp,
    lineHeight = 32.sp,
    letterSpacing = (-0.03).em,
    textAlign = TextAlign.Center
)

/** The biggest number on a card. Its glow is added where the colour is known, by [replayGlow]. */
internal val ReplayBigNumber = ReplayHeadline.copy(
    fontWeight = FontWeight.Black,
    fontSize = 96.sp,
    lineHeight = 100.sp,
    letterSpacing = (-0.05).em
)

/** A title or a name set big, a step under the number. */
internal val ReplayTitle = ReplayHeadline.copy(fontWeight = FontWeight.Black, fontSize = 34.sp, lineHeight = 40.sp)

/** The sentence under a number, and list lines. */
internal val ReplayBody = TextStyle(
    fontFamily = ReplayTextFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 19.sp,
    lineHeight = 25.sp,
    textAlign = TextAlign.Center
)

/** Small labels over a value. */
internal val ReplayLabel = ReplayBody.copy(fontSize = 15.sp, lineHeight = 19.sp)

/** Used by the receipt's small print and the reveal's kicker. */
internal val ReplayKicker = TextStyle(
    fontFamily = ReplayMonoFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.18.em
)

/** A soft halo of the text's own colour, like the light behind Wrapped's big numbers. */
internal fun TextStyle.replayGlow(colour: Color): TextStyle =
    copy(color = colour, shadow = Shadow(colour.copy(alpha = GLOW_ALPHA), Offset.Zero, GLOW_RADIUS))

private const val GLOW_ALPHA = 0.55f
private const val GLOW_RADIUS = 56f
