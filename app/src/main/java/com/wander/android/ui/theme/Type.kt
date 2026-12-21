package com.wander.android.ui.theme

import androidx.annotation.FontRes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.wander.android.R

/**
 * Google Sans Flex, the variable font Material 3 Expressive's own "Rounded" style is built from
 * (OFL). It ships in the APK, as every font here does: fetched from Google Play services instead,
 * text started in Roboto and changed face under the reader on a first launch, and never got the
 * font at all on a phone without Play services. `res/font/google_sans_flex.ttf` is the family's
 * Latin, extended Latin and Vietnamese glyphs on its weight and `ROND` axes.
 */
internal fun variableFont(@FontRes font: Int, weight: FontWeight, vararg axes: FontVariation.Setting) = Font(
    resId = font,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight), *axes)
)

val WandaFontFamily = FontFamily(
    listOf(
        FontWeight.Normal,
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
        FontWeight.Black
    ).map { variableFont(R.font.google_sans_flex, it) }
)

/**
 * How far up the family's 0–100 `ROND` axis titles sit. Short of the maximum: full roundness on a
 * *bold* weight starts eating into letterform distinctiveness at these sizes, and the brief asked
 * for noticeably rounder, not cartoonish.
 */
private const val TITLE_ROUNDNESS = 65f

/** Titles: the same font, rounder. */
private val WandaRoundedFontFamily = FontFamily(
    listOf(
        FontWeight.Medium,
        FontWeight.SemiBold,
        FontWeight.Bold,
        FontWeight.ExtraBold,
        FontWeight.Black
    ).map { variableFont(R.font.google_sans_flex, it, FontVariation.Setting("ROND", TITLE_ROUNDNESS)) }
)

/**
 * Compose defaults to trimming the line box to the requested `lineHeight`, and Material's `Tab`
 * positions a label by its last baseline inside a fixed 48 dp slot — between them the descender of
 * a tall-descender glyph ("Playlists") was being clipped. Centring the glyphs in the line box and
 * trimming nothing keeps every tail intact regardless of which font is loaded.
 */
private val FullLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

internal val WandaTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 54.sp,
        lineHeight = 60.sp,
        letterSpacing = (-1).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = WandaRoundedFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.3.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    labelMedium = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp
    ),
    labelSmall = TextStyle(
        fontFamily = WandaFontFamily,
        lineHeightStyle = FullLineHeight,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)
