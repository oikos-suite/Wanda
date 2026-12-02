package com.wander.android.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

/**
 * A row's second line led by why the row is where it is — "38 plays", "Yesterday" — in the accent
 * colour, when a list is in an order that has a reason. [line] alone when [reason] is null.
 */
@Composable
internal fun reasonedLine(reason: String?, line: String): AnnotatedString {
    if (reason == null) return AnnotatedString(line)
    val accent = MaterialTheme.colorScheme.primary
    return buildAnnotatedString {
        withStyle(SpanStyle(color = accent, fontWeight = FontWeight.Bold)) { append(reason) }
        if (line.isNotEmpty()) {
            append(REASON_SEPARATOR)
            append(line)
        }
    }
}

private const val REASON_SEPARATOR = " · "
