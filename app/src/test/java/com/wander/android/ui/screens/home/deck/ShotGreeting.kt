package com.wander.android.ui.screens.home.deck

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wander.android.ui.screens.home.HeaderTop

/** The greeting's row as Home lays it out, without the line on sources, which needs the app. */
@Composable
internal fun ShotGreeting(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 88.dp, top = HeaderTop).heightIn(min = 52.dp)
    ) {
        Text("Bonsoir", style = MaterialTheme.typography.headlineLarge)
    }
}
