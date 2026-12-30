package com.wander.android.ui.screens.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.text.uiText
import com.wander.android.data.model.SourceType
import com.wander.android.data.sources.navidrome.home.HomeAddress
import com.wander.android.data.sources.navidrome.home.HomeSaved
import com.wander.android.data.sources.navidrome.home.HomeState
import com.wander.android.data.sources.navidrome.home.HomeStatus
import com.wander.android.ui.components.GroupedCard
import com.wander.android.ui.components.HomeAddressNotice
import com.wander.android.ui.components.SourceIcon
import com.wander.android.ui.screens.login.NavidromeLoginEdits
import com.wander.android.ui.screens.login.NavidromeLoginForm
import com.wander.android.ui.screens.login.NavidromeLoginState
import okhttp3.HttpUrl.Companion.toHttpUrl

private val Address = HomeAddress("https://music.exemple.com".toHttpUrl(), "http://192.168.1.5:4533".toHttpUrl(), null)

/** The sources of the Connections page, the home address in each of the states it can be in. */
@Composable
internal fun ConnectionsShotPage(dark: Boolean) = ShotFrame(dark) {
    SettingsPageFrame(
        title = stringResource(R.string.settings_category_connections),
        contentPadding = PaddingValues(top = 32.dp, bottom = 96.dp),
        onBack = {}
    ) {
        item(key = "sources") {
            GroupedCard(
                items = buildList<@Composable () -> Unit> {
                    add {
                        SettingsRow(
                            title = stringResource(R.string.common_navidrome),
                            subtitle = stringResource(R.string.settings_connected_to, "https://music.exemple.com"),
                            onClick = {},
                            leading = { SourceIcon(SourceType.NAVIDROME) }
                        )
                    }
                    HomeStatus.entries.forEach { status ->
                        add { HomeAddressSetting(HomeState(status, Address), onClick = {}) }
                    }
                }
            )
        }
    }
}

@Composable
internal fun HomeAddressDialogShotPage(dark: Boolean, refused: Boolean) = ShotFrame(dark) {
    HomeAddressDialog(
        editor = HomeAddressEditor(
            text = "192.168.1.5:4533",
            canRemove = !refused,
            error = if (refused) uiText(R.string.home_address_needs_https) else null
        ),
        onTextChange = {},
        onSave = {},
        onRemove = {},
        onDismiss = {}
    )
}

@Composable
internal fun HomeAddressNoticeShotPage(dark: Boolean) = ShotFrame(dark) {
    HomeAddressNotice(HomeSaved.NOT_ANSWERING, onDismiss = {})
}

@Composable
internal fun NavidromeLoginShotPage(dark: Boolean) = ShotFrame(dark) {
    Surface {
        NavidromeLoginForm(
            state = NavidromeLoginState(serverUrl = "music.exemple.com"),
            edits = NavidromeLoginEdits({}, {}, {}, {}),
            onSignIn = {},
            onCancel = {}
        )
    }
}
