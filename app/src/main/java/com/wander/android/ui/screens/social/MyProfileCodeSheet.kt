package com.wander.android.ui.screens.social

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.ui.components.WandaSheet

/** "My code" from your own page: the same short-lived QR the Friends tab shows, in a sheet of its own. */
@Composable
internal fun MyProfileCodeSheet(
    code: String?,
    @StringRes error: Int?,
    onRefresh: () -> Unit,
    onRevoke: () -> Unit,
    onDismiss: () -> Unit
) {
    WandaSheet(onDismissRequest = onDismiss, glow = MaterialTheme.colorScheme.primary) {
        Text(
            text = stringResource(R.string.social_my_code),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
        FriendCodePanel(
            visible = true,
            code = code,
            error = error,
            onRefresh = onRefresh,
            onRevoke = onRevoke,
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)
        )
    }
}
