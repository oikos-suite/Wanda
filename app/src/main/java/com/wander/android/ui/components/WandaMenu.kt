package com.wander.android.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/**
 * Every small menu that opens off a button: a round-cornered card on the raised tone, lifted a
 * little off the page. Half of them had been given this look one by one and the rest still wore
 * the stock square one, so the same tap opened a different app from one screen to the next.
 */
@Composable
fun WandaMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit
) = DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    offset = offset,
    shape = MenuShape,
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    shadowElevation = 6.dp,
    content = content
)

private val MenuShape = RoundedCornerShape(20.dp)
