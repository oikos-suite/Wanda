package com.wander.android.ui.bar

import androidx.annotation.StringRes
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.util.lerp
import com.wander.android.R
import com.wander.android.ui.components.rememberHaptics

/** What is typed in the bar's search field, and what it asks for. */
internal class BarSearchCalls(
    val onQueryChange: (String) -> Unit,
    val onListen: () -> Unit,
    /** The open field's button with nothing typed: back to the tabs. */
    val onClose: () -> Unit,
    val onFocusChanged: (Boolean) -> Unit,
    /** The cursor asked for from outside is there. */
    val onFocusTaken: () -> Unit
)

/**
 * The bar's search field: closed, the last of its tabs, a magnifier alone; [open], the whole row,
 * with the button that names a song playing nearby and the one that closes it. Closed, it is
 * already the field itself, so the tap that opens it also puts the cursor in it.
 */
@Composable
internal fun BarSearch(
    query: String,
    open: () -> Float,
    wantsFocus: Boolean,
    calls: BarSearchCalls,
    modifier: Modifier = Modifier
) {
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
    val label = stringResource(R.string.nav_search)
    BasicTextField(
        value = query,
        onValueChange = calls.onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        decorationBox = { field -> SearchFace(label, isEmpty = query.isEmpty(), open, calls, field) },
        modifier = modifier
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .focusRequester(focus)
            .onFocusChanged {
                if (it.isFocused) haptics.toggled(true)
                calls.onFocusChanged(it.isFocused)
            }
    )
}

@Composable
private fun SearchFace(
    label: String,
    isEmpty: Boolean,
    open: () -> Float,
    calls: BarSearchCalls,
    field: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isOpen by remember(open) { derivedStateOf { open() > HALF_WAY } }
    Layout(
        contents = listOf(
            { Icon(Icons.Outlined.Search, contentDescription = null, tint = scheme.onSurface) },
            {
                Box(contentAlignment = Alignment.CenterStart) {
                    if (isEmpty) {
                        val style = MaterialTheme.typography.bodyLarge
                        Text(label, color = scheme.onSurfaceVariant, maxLines = 1, style = style)
                    }
                    field()
                }
            },
            // Not there at all while closed, or a tap on the magnifier could reach them.
            { if (isOpen) SearchButtons(isEmpty, calls) }
        )
    ) { (icons, words, buttons), constraints ->
        val height = constraints.maxHeight
        val iconSize = IconSize.roundToPx()
        val icon = icons.single().measure(Constraints.fixed(iconSize, iconSize))
        val ends = buttons.map { it.measure(Constraints.fixed(height, height)) }
        val textStart = (IconStart + IconSize + IconToText).roundToPx()
        val textEnd = constraints.maxWidth - ends.sumOf { it.width }
        val text = words.single().measure(Constraints(maxWidth = (textEnd - textStart).coerceAtLeast(0)))
        layout(constraints.maxWidth, height) {
            // In the middle of its tab, then at the start of the row.
            val iconStart = lerp((constraints.maxWidth - iconSize) / 2, IconStart.roundToPx(), open())
            icon.placeRelative(iconStart, (height - iconSize) / 2)
            val shown = ((open() - HALF_WAY) / HALF_WAY).coerceIn(0f, 1f)
            text.placeRelativeWithLayer(textStart, (height - text.height) / 2) { alpha = shown }
            ends.forEachIndexed { i, button ->
                button.placeRelativeWithLayer(textEnd + height * i, 0) { alpha = shown }
            }
        }
    }
}

@Composable
private fun SearchButtons(isEmpty: Boolean, calls: BarSearchCalls) {
    val haptics = rememberHaptics()
    if (isEmpty) {
        EndButton(Icons.Outlined.MusicNote, R.string.nav_identify_what_s_playing) {
            haptics.confirmed()
            calls.onListen()
        }
    }
    EndButton(Icons.Outlined.Close, if (isEmpty) R.string.nav_close_search else R.string.nav_clear_search) {
        haptics.settled()
        if (isEmpty) calls.onClose() else calls.onQueryChange("")
    }
}

@Composable
private fun EndButton(icon: ImageVector, @StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = stringResource(label), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private val IconSize = 24.dp
private val IconStart = 14.dp
private val IconToText = 12.dp
private const val HALF_WAY = 0.5f
