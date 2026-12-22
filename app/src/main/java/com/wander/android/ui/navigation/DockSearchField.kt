package com.wander.android.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.GLASS_CONTROL_ALPHA
import com.wander.android.ui.components.LocalGlass
import com.wander.android.ui.components.rememberHaptics

/**
 * Expressive dock search field with animated icons and morphing container shape.
 */
@Composable
internal fun DockSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onListen: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    /** Set to put the cursor here from outside; [onFocusRequestHandled] is called once it has. */
    focusRequested: Boolean = false,
    onFocusRequestHandled: () -> Unit = {}
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val searching = query.isNotEmpty()
    val haptics = rememberHaptics()
    var isFocused by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusRequested) {
        if (focusRequested) {
            focusRequester.requestFocus()
            onFocusRequestHandled()
        }
    }

    // On the dock's glass the field lets some of it through too, or the glass is only a rim.
    val container = MaterialTheme.colorScheme.surfaceContainerLowest.let {
        if (LocalGlass.current == null) it else it.copy(alpha = GLASS_CONTROL_ALPHA)
    }
    val colors = TextFieldDefaults.colors(
        focusedContainerColor = container,
        unfocusedContainerColor = container,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent
    )
    val interactionSource = remember { MutableInteractionSource() }
    // Material's own field keeps 16 dp above and below its text, which in a control this low leaves
    // less than one line of larger text and slices its tails off. This one keeps [TextInset].
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        interactionSource = interactionSource,
        decorationBox = { innerTextField ->
            TextFieldDefaults.DecorationBox(
                value = query,
                innerTextField = innerTextField,
                enabled = true,
                singleLine = true,
                visualTransformation = VisualTransformation.None,
                interactionSource = interactionSource,
                placeholder = { Text(stringResource(R.string.nav_search_here), maxLines = 1) },
                leadingIcon = { SearchLeading(searching, onListen) },
                trailingIcon = { ClearSearch(searching, onClear = { onQueryChange("") }) },
                shape = if (isFocused) CircleShape else MaterialTheme.shapes.extraLarge,
                colors = colors,
                contentPadding = TextFieldDefaults.contentPaddingWithoutLabel(top = TextInset, bottom = TextInset)
            )
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = { keyboard?.hide() }
        ),
        modifier = modifier.focusRequester(focusRequester).onFocusChanged { state ->
            if (isFocused != state.isFocused) {
                isFocused = state.isFocused
                haptics.toggled(isFocused)
            }
            onFocusChanged(state.isFocused)
        }
    )
}

/** Listening for a song while there is nothing to search for; the magnifier once there is. */
@Composable
private fun SearchLeading(searching: Boolean, onListen: () -> Unit) {
    val haptics = rememberHaptics()
    val motion = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = searching,
        transitionSpec = {
            (fadeIn(motion.defaultEffectsSpec()) + scaleIn(motion.fastSpatialSpec(), initialScale = 0.6f)) togetherWith
                (fadeOut(motion.fastEffectsSpec()) + scaleOut(motion.fastSpatialSpec(), targetScale = 0.6f))
        },
        label = "searchLeading"
    ) { active ->
        if (active) {
            Icon(Icons.Outlined.Search, contentDescription = null)
        } else {
            IconButton(onClick = {
                haptics.confirmed()
                onListen()
            }) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = stringResource(R.string.nav_identify_what_s_playing)
                )
            }
        }
    }
}

@Composable
private fun ClearSearch(searching: Boolean, onClear: () -> Unit) {
    val haptics = rememberHaptics()
    AnimatedVisibility(
        visible = searching,
        enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleIn(MaterialTheme.motionScheme.fastSpatialSpec(), initialScale = 0.6f),
        exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
            scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.6f)
    ) {
        IconButton(onClick = {
            haptics.settled()
            onClear()
        }) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.nav_clear_search))
        }
    }
}

private val TextInset = 8.dp
