package com.wander.android.ui.screens.settings

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wander.android.R

/** Opens the phone's own camera, which reads the dashboard's pairing code and hands Wanda its link. */
@Composable
internal fun ScanPairingCodeButton(enabled: Boolean) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = context::openCamera,
        enabled = enabled,
        shapes = ButtonDefaults.shapes(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            imageVector = Icons.Rounded.QrCode2,
            contentDescription = null,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(stringResource(R.string.settings_scan_pairing_qr_code))
    }
}

private fun Context.openCamera() {
    runCatching { startCamera(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA) }
        .recoverCatching { startCamera(MediaStore.ACTION_IMAGE_CAPTURE) }
        .onFailure { Toast.makeText(this, R.string.agro_pairing_camera_failed, Toast.LENGTH_SHORT).show() }
}

private fun Context.startCamera(action: String) =
    startActivity(Intent(action).apply { flags = Intent.FLAG_ACTIVITY_NEW_TASK })
