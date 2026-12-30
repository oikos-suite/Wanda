package com.wander.android.ui.screens.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.permissions.rememberLocalNetworkGate
import com.wander.android.data.sources.navidrome.home.HomeState
import com.wander.android.data.sources.navidrome.home.HomeStatus
import com.wander.android.ui.components.HomeAddressNotice
import okhttp3.HttpUrl

/** The Navidrome server's home address: which address is in use now, and where to change it. */
@Composable
internal fun HomeAddressRow(modifier: Modifier = Modifier, viewModel: HomeAddressViewModel = hiltViewModel()) {
    val home by viewModel.home.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    // Android 16 and later refuse a local address until this is granted, without saying so.
    val save = rememberLocalNetworkGate(viewModel::save)

    HomeAddressSetting(home, onClick = viewModel::open, modifier = modifier)

    editor?.let { open ->
        if (open.saved != null) {
            HomeAddressNotice(open.saved, onDismiss = viewModel::close)
        } else {
            HomeAddressDialog(
                editor = open,
                onTextChange = viewModel::onTextChange,
                onSave = save,
                onRemove = viewModel::remove,
                onDismiss = viewModel::close
            )
        }
    }
}

@Composable
internal fun HomeAddressSetting(home: HomeState, onClick: () -> Unit, modifier: Modifier = Modifier) = SettingsRow(
    modifier = modifier,
    title = stringResource(R.string.home_address_title),
    subtitle = when (home.status) {
        HomeStatus.NOT_SET -> stringResource(R.string.home_address_not_set)
        HomeStatus.UNCONFIRMED -> stringResource(R.string.home_address_unconfirmed)
        HomeStatus.AWAY -> stringResource(R.string.home_address_away)
        HomeStatus.CHECKING -> stringResource(R.string.home_address_checking)
        HomeStatus.SILENT -> stringResource(R.string.home_address_silent)
        HomeStatus.IN_USE -> stringResource(R.string.home_address_in_use, home.address?.home?.shown().orEmpty())
    },
    onClick = onClick,
    icon = Icons.Rounded.Home
)

/** An address the way people write it, without the slash an [HttpUrl] always ends in. */
internal fun HttpUrl.shown(): String = toString().trimEnd('/')
