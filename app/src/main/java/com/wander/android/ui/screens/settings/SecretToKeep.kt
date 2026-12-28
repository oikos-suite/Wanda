package com.wander.android.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** A passphrase or a code shown once, set apart as something to copy now rather than a receipt. */
@Composable
internal fun SecretToKeep(secret: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = secret,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(16.dp)
        )
    }
}

/**
 * Copied without a label that names it, and marked sensitive so the system does not preview it.
 *
 * A secret in the clipboard is already more exposure than this project would choose; showing it
 * in a paste-preview toast on top of that is avoidable.
 */
internal fun Context.copySecret(secret: String) {
    val clip = ClipData.newPlainText("", secret).apply {
        description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
}
