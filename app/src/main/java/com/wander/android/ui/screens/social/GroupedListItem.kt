package com.wander.android.ui.screens.social

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.EmblemShape
import com.wander.android.ui.components.ListPressDelayMillis
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.pressShrink
import com.wander.android.ui.components.rememberPressMorph
import com.wander.android.ui.components.trackPress
import com.wander.android.ui.theme.listSupporting
import com.wander.android.ui.theme.listTitle

/**
 * One strip of a grouped list: something to look at, two lines, and a way onwards.
 *
 * The friend list, the request lists and the Activity row are all this, so they line up and share
 * one hover colour instead of drifting apart as four near-identical rows would. [index] and [count]
 * place the strip in its group; it rounds off and sinks under the finger like a settings row does.
 */
@Composable
internal fun GroupedListItem(
    index: Int,
    count: Int,
    headline: String,
    supporting: String,
    onClick: () -> Unit,
    leading: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingColor: Color = MaterialTheme.colorScheme.outline,
    trailing: @Composable () -> Unit = { ListChevron() }
) {
    val morph = rememberPressMorph()
    Surface(
        onClick = onClick,
        shape = morph.shape(index, count),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth().trackPress(morph, ListPressDelayMillis)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .pressShrink(morph)
                .padding(start = 14.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
        ) {
            leading()
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.listTitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.listSupporting,
                    color = supportingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            trailing()
        }
    }
}

@Composable
internal fun ListChevron() {
    Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.outline,
        modifier = Modifier.padding(horizontal = 8.dp).size(24.dp)
    )
}

/** The small filled pill at the end of a row: Join, Accept, Cancel. */
@Composable
internal fun RowActionButton(label: String, onClick: () -> Unit) {
    PillButton(text = label, onClick = onClick, emphasis = ActionEmphasis.PRIMARY)
}

/** A grouped list's 48dp leading icon, in the shape the app keeps for things that are not people. */
@Composable
internal fun EmblemIcon(container: Color, size: Dp = 48.dp, content: @Composable () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .background(container, EmblemShape)
    ) { content() }
}
