package com.wander.android.ui.screens.library

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.R
import com.wander.android.core.database.entity.PodcastEntity
import com.wander.android.ui.components.ConfirmDialog
import com.wander.android.ui.components.EmptyState
import com.wander.android.ui.components.WandaNoticeHost
import com.wander.android.ui.components.headerInset
import com.wander.android.ui.components.nestedListInset
import com.wander.android.ui.components.pageGlow
import com.wander.android.ui.components.rememberShelfEntranceScale

private const val OPML_MIME = "text/x-opml"
private const val OPML_FILE_NAME = "wanda-podcasts.opml"

/** The feeds the listener follows: add one, import or export them as OPML, check for episodes, remove. */
@Composable
internal fun PodcastSubscriptionsScreen(
    contentPadding: PaddingValues,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    viewModel: PodcastSubscriptionsViewModel = hiltViewModel()
) {
    val subscriptions by viewModel.subscriptions.collectAsStateWithLifecycle()
    val busy by viewModel.isBusy.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = context.getString(message.res, *message.args.toTypedArray())
            snackbar.showSnackbar(text, withDismissAction = true)
        }
    }

    var showAdd by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<PodcastEntity?>(null) }
    // Any file, not just OPML: pickers tag .opml inconsistently, and a wrong pick fails with a message.
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::importOpml)
    }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(OPML_MIME)) { uri ->
        uri?.let(viewModel::exportOpml)
    }
    val listState = rememberLazyListState()
    val callbacks = PodcastHeaderCallbacks(
        onBack = onBack,
        onSearch = onOpenSearch,
        onAdd = { showAdd = true },
        onRefresh = viewModel::refresh,
        onImport = { importLauncher.launch(arrayOf("*/*")) },
        onExport = { exportLauncher.launch(OPML_FILE_NAME) }
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().pageGlow(listState).padding(contentPadding.headerInset())) {
            PodcastSubscriptionsHeader(
                count = subscriptions?.size,
                busy = busy,
                callbacks = callbacks,
                lifted = listState.canScrollBackward
            )
            if (busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())

            SubscriptionList(
                subscriptions = subscriptions,
                listState = listState,
                contentPadding = contentPadding,
                onAdd = { showAdd = true },
                onRemove = { removing = it },
                onAutoDownloadChange = viewModel::setAutoDownload
            )
        }
        WandaNoticeHost(snackbar, modifier = Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }

    if (showAdd) AddPodcastDialog(onConfirm = viewModel::add, onDismiss = { showAdd = false })
    removing?.let { podcast ->
        ConfirmDialog(
            title = stringResource(R.string.podcasts_unsubscribe_title, podcast.title),
            message = stringResource(R.string.podcasts_unsubscribe_message),
            confirmLabel = stringResource(R.string.podcasts_unsubscribe),
            onConfirm = { viewModel.remove(podcast.feedUrl) },
            onDismiss = { removing = null }
        )
    }
}

/** The followed feeds as grouped rows, or the empty state that offers to add one. */
@Composable
private fun SubscriptionList(
    subscriptions: List<PodcastEntity>?,
    listState: LazyListState,
    contentPadding: PaddingValues,
    onAdd: () -> Unit,
    onRemove: (PodcastEntity) -> Unit,
    onAutoDownloadChange: (String, Boolean) -> Unit
) {
    when {
        subscriptions == null -> Unit
        subscriptions.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyState(
                title = R.string.podcasts_subscriptions_empty_title,
                message = R.string.podcasts_subscriptions_empty_message,
                icon = Icons.Rounded.Podcasts,
                actionLabel = R.string.podcasts_add,
                onAction = onAdd
            )
        }
        else -> LazyColumn(
            state = listState,
            contentPadding = contentPadding.nestedListInset(),
            modifier = Modifier.fillMaxSize().padding(top = 8.dp)
        ) {
            itemsIndexed(subscriptions, key = { _, podcast -> podcast.feedUrl }) { index, podcast ->
                PodcastSubscriptionRow(
                    podcast = podcast,
                    index = index,
                    count = subscriptions.size,
                    onRemove = { onRemove(podcast) },
                    onAutoDownloadChange = { onAutoDownloadChange(podcast.feedUrl, it) },
                    modifier = Modifier.animateItem().scale(rememberShelfEntranceScale(index))
                )
            }
        }
    }
}
