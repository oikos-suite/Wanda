package com.wander.android.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit

/**
 * One line, always: text that does not fit steps its size down to [smallest] instead of wrapping
 * onto a second line it has no room for, or losing its end. Only past that is it cut, with an
 * ellipsis. For names that have to be read whole: a page's title, a button's label.
 */
@Composable
internal fun FittedText(text: String, style: TextStyle, smallest: TextUnit, modifier: Modifier = Modifier) {
    BasicText(
        text = text,
        style = style.copy(color = LocalContentColor.current),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        autoSize = TextAutoSize.StepBased(minFontSize = smallest, maxFontSize = style.fontSize),
        modifier = modifier
    )
}
