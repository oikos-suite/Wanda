package com.wander.android.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A small capitalised label over a group of rows, the menus' "Artiste" / "Album" overline. */
@Composable
internal fun SectionOverline(
    text: String,
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(start = 24.dp, end = 24.dp, top = 22.dp, bottom = 8.dp)
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 1.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(padding)
    )
}
