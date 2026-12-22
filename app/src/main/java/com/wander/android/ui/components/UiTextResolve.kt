package com.wander.android.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.wander.android.core.text.UiText

/** This message in the app's language, read again when the language changes. */
@Composable
internal fun UiText.text(): String = resolve(LocalContext.current)
