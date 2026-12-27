package com.wander.android.ui.screens.library

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.PageInset

/** A quiet line over a Library list that has something to say about itself, such as what is still to come. */
@Composable
internal fun LibraryListNote(text: String?) {
    if (text == null) return
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = TABULAR_FIGURES),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth().padding(horizontal = PageInset, vertical = 8.dp)
    )
}

/** Figures of one width, so a count does not jiggle the line as it changes. */
private const val TABULAR_FIGURES = "tnum"
