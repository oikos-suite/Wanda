package com.wander.android.ui.screens.settings

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.MainActivity
import com.wander.android.R
import com.wander.android.data.report.BugReport
import com.wander.android.ui.components.ConfirmRequest
import com.wander.android.ui.components.GroupedCard
import com.wander.android.ui.components.rememberConfirmState
import com.wander.android.ui.components.text

/** The bug report: all of its text, and the two things to do with it, share it or delete its crashes. */
@Composable
internal fun BugReportScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    viewModel: BugReportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    LaunchedEffect(viewModel, context) { viewModel.shares.collect(context::shareBugReport) }
    BugReportPage(state, contentPadding, onBack, viewModel::share, viewModel::deleteCrashes)
}

@Composable
internal fun BugReportPage(
    state: BugReportUiState,
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onDeleteCrashes: () -> Unit
) {
    val confirm = rememberConfirmState()
    val delete = ConfirmRequest(
        title = stringResource(R.string.bug_report_delete_title),
        message = stringResource(R.string.bug_report_delete_message),
        confirmLabel = stringResource(R.string.common_delete),
        onConfirm = onDeleteCrashes,
        icon = Icons.Rounded.Delete
    )
    SettingsPageFrame(
        title = stringResource(R.string.bug_report_title),
        contentPadding = contentPadding,
        onBack = onBack
    ) {
        item(key = "actions") {
            BugReportActions(state.report, onShare = onShare, onDelete = { confirm.ask(delete) })
        }
        state.failure?.let { failure ->
            item(key = "failure") {
                Text(
                    text = failure.text(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 8.dp)
                )
            }
        }
        state.report?.let { reportText(it) }
    }
}

@Composable
private fun BugReportActions(report: BugReport?, onShare: () -> Unit, onDelete: () -> Unit) {
    val share = @Composable {
        SettingsRow(
            title = stringResource(R.string.bug_report_share),
            subtitle = stringResource(R.string.bug_report_share_subtitle),
            onClick = onShare,
            enabled = report != null,
            icon = Icons.Rounded.Share
        )
    }
    val delete = @Composable {
        SettingsRow(
            title = stringResource(R.string.bug_report_delete),
            subtitle = stringResource(R.string.bug_report_delete_subtitle),
            onClick = onDelete,
            destructive = true,
            icon = Icons.Rounded.Delete
        )
    }
    GroupedCard(items = if (report?.hasCrashes == true) listOf(share, delete) else listOf(share))
}

/** Every word of the file, a card to each part so that a long stack trace is only laid out once reached. */
private fun LazyListScope.reportText(report: BugReport) {
    item(key = "contents") { SettingsSection(stringResource(R.string.bug_report_contents)) }
    itemsIndexed(report.sections, key = { index, _ -> "section_$index" }) { _, section ->
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                Text(section.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = section.body,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

/** Opens the system's share sheet on the report, for the one app picked to read. */
internal fun Context.shareBugReport(uri: Uri) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(null, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    // Wanda takes shared text too, to find links in it: offering it here would lead nowhere.
    val chooser = Intent.createChooser(send, getString(R.string.bug_report_share))
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, MainActivity::class.java)))
    startActivity(chooser)
}
