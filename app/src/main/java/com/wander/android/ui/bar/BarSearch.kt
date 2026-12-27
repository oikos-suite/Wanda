package com.wander.android.ui.bar

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wander.android.R
import com.wander.android.ui.components.GLASS_CONTROL_ALPHA
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.rememberHaptics

/** What is typed in the bar's search field, and what it asks for. */
internal class BarSearchCalls(
    val onQueryChange: (String) -> Unit,
    val onListen: () -> Unit,
    val onFocusChanged: (Boolean) -> Unit,
    /** The cursor asked for from outside is there. */
    val onFocusTaken: () -> Unit
)

/**
 * The bar's search field. It is as wide as the tabs leave it, down to its icon alone: the word in
 * it, and the button that names a song playing nearby, are there only where they fit.
 */
@Composable
internal fun BarSearch(query: String, wantsFocus: Boolean, calls: BarSearchCalls, modifier: Modifier = Modifier) {
    val keyboard = LocalSoftwareKeyboardController.current
    val haptics = rememberHaptics()
    val focus = remember { FocusRequester() }
    LaunchedEffect(wantsFocus) {
        if (wantsFocus) {
            focus.requestFocus()
            calls.onFocusTaken()
        }
    }
    val scheme = MaterialTheme.colorScheme
    // On glass the field lets some of it through too, or the glass is only a rim.
    val container = scheme.surfaceContainerLowest.let {
        if (LocalGlass.current == null) it else it.copy(alpha = GLASS_CONTROL_ALPHA)
    }
    val label = stringResource(R.string.nav_search)
    BasicTextField(
        value = query,
        onValueChange = calls.onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface, fontSize = WordSize),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        decorationBox = { field -> SearchFace(label, isEmpty = query.isEmpty(), calls, field) },
        modifier = modifier
            .clip(CircleShape)
            .background(container)
            .semantics { contentDescription = label }
            .focusRequester(focus)
            .onFocusChanged {
                if (it.isFocused) haptics.toggled(true)
                calls.onFocusChanged(it.isFocused)
            }
    )
}

@Composable
private fun SearchFace(label: String, isEmpty: Boolean, calls: BarSearchCalls, field: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val haptics = rememberHaptics()
    Layout(
        contents = listOf(
            { Icon(Icons.Outlined.Search, contentDescription = null, tint = scheme.onSurfaceVariant) },
            { Box { field() } },
            {
                if (isEmpty) {
                    Text(label, fontSize = WordSize, color = scheme.onSurfaceVariant, maxLines = 1)
                }
            },
            {
                if (isEmpty) {
                    EndButton(Icons.Outlined.MusicNote, R.string.nav_identify_what_s_playing) {
                        haptics.confirmed()
                        calls.onListen()
                    }
                } else {
                    EndButton(Icons.Outlined.Close, R.string.nav_clear_search) {
                        haptics.settled()
                        calls.onQueryChange("")
                    }
                }
            }
        )
    ) { parts, constraints ->
        val (icons, fields, words) = parts
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val iconSize = IconSize.roundToPx()
        val textStart = (IconStart + IconSize + IconToText).roundToPx()
        val icon = icons.single().measure(Constraints.fixed(iconSize, iconSize))
        val word = words.firstOrNull()?.measure(Constraints())
        val wordFits = word != null && textStart + word.width + WordEnd.roundToPx() <= width
        val button = parts.last().single().measure(Constraints.fixed(height, height))
        val buttonFits = textStart + (word?.width ?: LeastTyped.roundToPx()) + height <= width
        val textEnd = if (buttonFits) width - height else width - IconStart.roundToPx()
        val text = fields.single().measure(Constraints(maxWidth = (textEnd - textStart).coerceAtLeast(0)))
        layout(width, height) {
            // In the middle of a field no wider than it, at the start of any other.
            icon.placeRelative(minOf(IconStart.roundToPx(), (width - iconSize) / 2), (height - iconSize) / 2)
            text.placeRelative(textStart, (height - text.height) / 2)
            if (wordFits) word?.placeRelative(textStart, (height - word.height) / 2)
            if (buttonFits) button.placeRelative(width - height, 0)
        }
    }
}

@Composable
private fun EndButton(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val IconSize = 24.dp
private val IconStart = 16.dp
private val IconToText = 8.dp
private val WordEnd = 10.dp
private val WordSize = 15.sp
private val LeastTyped = 48.dp
