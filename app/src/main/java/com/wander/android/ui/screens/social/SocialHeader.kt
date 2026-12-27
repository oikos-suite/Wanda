package com.wander.android.ui.screens.social

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.PageInset
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.theme.pageTitle

/** The top of the Friends tab, like the Library's: its name, and the two things you do *to* the roster. */
@Composable
internal fun SocialHeader(
    state: SocialUiState,
    contentPadding: PaddingValues,
    onOpenOffGrid: () -> Unit,
    onFindPeople: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(contentPadding.headerInset())
            .padding(start = PageInset, end = 8.dp, top = 12.dp, bottom = 4.dp)
            .fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.nav_friends),
            style = MaterialTheme.typography.pageTitle(),
            modifier = Modifier.weight(1f)
        )
        // Off-grid stays outside the `isPaired` gate, unlike everything beside it: it is the one
        // thing on this tab that works with no server at all, so hiding it until an account exists
        // would hide it from exactly the person it was built for.
        IconButton(onClick = onOpenOffGrid) {
            Icon(Icons.Rounded.Sensors, contentDescription = stringResource(R.string.social_share_off_grid))
        }
        if (state.isPaired) {
            IconButton(onClick = onFindPeople) {
                Icon(Icons.Rounded.PersonAdd, contentDescription = stringResource(R.string.common_find_people))
            }
        }
    }
}
