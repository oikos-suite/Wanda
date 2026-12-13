package com.wander.android.ui.screens.social

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wander.android.R
import com.wander.android.core.p2p.NearbyPeers
import com.wander.android.core.p2p.OffGridLink
import com.wander.android.ui.components.ActionEmphasis
import com.wander.android.ui.components.ConnectedGroup
import com.wander.android.ui.components.ConnectedSize
import com.wander.android.ui.components.MenuAction
import com.wander.android.ui.components.PillButton
import com.wander.android.ui.components.RoundBadge

/** Why this screen exists, in the two sentences that decide whether anyone turns it on. */
@Composable
internal fun OffGridExplainer() {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.social_encrypted_nothing_leaves_two_phones),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = stringResource(R.string.social_share_music_someone_beside_over),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Being findable and stopping, as one connected pair. While findable, the wide half shows it is on
 * in the primary container and the stop half sits beside it in the error colour.
 */
@Composable
internal fun OffGridSharingToggle(isAdvertising: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    val on = stringResource(R.string.offgrid_findable_on)
    val off = stringResource(R.string.social_findable)
    val find = if (isAdvertising) {
        MenuAction(Icons.Rounded.Sensors, on, selected = true, onClick = onStop)
    } else {
        MenuAction(Icons.Rounded.Visibility, off, ActionEmphasis.PRIMARY, onClick = onStart)
    }
    val stop = MenuAction(
        Icons.Rounded.StopCircle,
        stringResource(R.string.social_stop_sharing),
        ActionEmphasis.DANGER,
        onClick = onStop
    )
    ConnectedGroup(
        actions = if (isAdvertising) listOf(find, stop) else listOf(find),
        size = ConnectedSize.ROW,
        weights = if (isAdvertising) listOf(FIND_WEIGHT, 1f) else listOf(1f),
        text = { if (it === find) it.label else "" },
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 18.dp)
    )
}

@Composable
internal fun SearchingRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)
    ) {
        LoadingIndicator(modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.social_looking_phones_nearby),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** One device in the room, as a grouped row with Connect as a pill at its end. */
@Composable
internal fun PeerRow(
    peer: NearbyPeers.Peer,
    index: Int,
    count: Int,
    isLinked: Boolean,
    isBusy: Boolean,
    onClick: () -> Unit
) {
    OffGridRow(
        index = index,
        count = count,
        badge = { RoundBadge(Icons.Rounded.BluetoothSearching) },
        headline = stringResource(R.string.common_device, peer.beacon.shortFingerprint()),
        supporting = stringResource(if (isLinked) R.string.offgrid_connected_encrypted else signalWord(peer.rssi))
    ) {
        when {
            isLinked -> Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.social_linked))
            isBusy -> LoadingIndicator(modifier = Modifier.size(24.dp))
            else -> PillButton(stringResource(R.string.social_connect), onClick = onClick)
        }
    }
}

/**
 * A live link, on whichever phone is reading it. The first one carries listening along, which
 * follows whatever the linked phone plays; disconnecting is the row's long press.
 */
@Composable
internal fun ConnectedRow(
    link: OffGridLink,
    index: Int,
    count: Int,
    listenAlong: OffGridListenAlong?,
    onDisconnect: (OffGridLink) -> Unit
) {
    val role = when (link.role) {
        OffGridLink.Role.INITIATED -> stringResource(R.string.offgrid_connected_encrypted)
        OffGridLink.Role.ACCEPTED -> stringResource(R.string.offgrid_connected_to_you_encrypted)
    }
    val disconnect = stringResource(R.string.social_disconnect)
    OffGridRow(
        index = index,
        count = count,
        badge = {
            RoundBadge(
                Icons.Rounded.Lock,
                container = MaterialTheme.colorScheme.primaryContainer,
                content = MaterialTheme.colorScheme.onPrimaryContainer
            )
        },
        headline = stringResource(R.string.common_device, shortId(link.deviceId)),
        supporting = listenAlong?.line() ?: role,
        onLongClick = { onDisconnect(link) },
        longClickLabel = disconnect
    ) {
        if (listenAlong != null) {
            PillButton(
                text = stringResource(
                    if (listenAlong.isFollowing) R.string.offgrid_stop_following else R.string.offgrid_listen_along
                ),
                onClick = if (listenAlong.isFollowing) listenAlong.onStop else listenAlong.onStart,
                emphasis = if (listenAlong.isFollowing) ActionEmphasis.TONAL else ActionEmphasis.PRIMARY
            )
        }
    }
}

private fun shortId(deviceId: Int): String = "%08X".format(deviceId).chunked(4).joinToString(" ")

@StringRes
private fun signalWord(rssi: Int): Int = when {
    rssi > -55 -> R.string.offgrid_signal_here
    rssi > -70 -> R.string.offgrid_signal_nearby
    else -> R.string.offgrid_signal_far
}

@Composable
internal fun UnsupportedNotice() {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(20.dp)
    ) {
        Text(
            text = stringResource(R.string.social_phone_cannot_found_off_grid),
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(R.string.social_being_findable_needs_bluetooth_peripheral),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Being findable, labelled, against the stop segment beside it. */
private const val FIND_WEIGHT = 2.4f
