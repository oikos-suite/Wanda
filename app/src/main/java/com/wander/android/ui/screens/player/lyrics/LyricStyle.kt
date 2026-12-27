package com.wander.android.ui.screens.player.lyrics

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The lines' lettering: large and heavy, to be read from across a room. */
@Composable
@ReadOnlyComposable
internal fun lyricStyle(): TextStyle = MaterialTheme.typography.headlineLarge.copy(
    fontSize = 33.sp,
    lineHeight = 40.sp,
    fontWeight = FontWeight.ExtraBold,
    letterSpacing = (-0.5).sp
)
