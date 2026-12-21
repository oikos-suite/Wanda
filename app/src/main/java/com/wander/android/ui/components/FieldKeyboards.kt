package com.wander.android.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType

/** For a user name or a code: nothing the keyboard should correct, capitalise or learn as a word. */
internal fun identifierKeyboard(imeAction: ImeAction = ImeAction.Done) = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    imeAction = imeAction
)

/** For a web address. */
internal fun addressKeyboard(imeAction: ImeAction = ImeAction.Done) = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Uri,
    imeAction = imeAction
)

/** For a name or a sentence someone writes themselves. */
internal fun sentenceKeyboard(imeAction: ImeAction = ImeAction.Default) = KeyboardOptions(
    capitalization = KeyboardCapitalization.Sentences,
    imeAction = imeAction
)

/** For a password, a passphrase or a key: a keyboard that neither suggests nor remembers it. */
internal fun secretKeyboard(imeAction: ImeAction = ImeAction.Done) = KeyboardOptions(
    capitalization = KeyboardCapitalization.None,
    autoCorrectEnabled = false,
    keyboardType = KeyboardType.Password,
    imeAction = imeAction
)
