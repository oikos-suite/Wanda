package com.wander.android.ui.screens.welcome

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wander.android.core.permissions.rememberPermissionGate
import com.wander.android.ui.components.staticPageGlow
import kotlinx.coroutines.launch

private const val STEP_SOURCES = 0
private const val STEP_RECOGNITION = 1
private const val STEP_GESTURES = 2
private const val STEP_COUNT = 3

/**
 * First-run setup, as three steps: where your music comes from, the one optional capability that
 * needs a download, and how the player is driven. Everything here is skippable — music on the
 * device works with nothing configured — and every part is reachable again later from Settings.
 *
 * Gestures come last because they are the only step that teaches rather than asks: the two before
 * it want a decision, and putting the thing with no buttons to press between them would read as a
 * step that had been skipped.
 *
 * Just the pager shell — each step is its own file: [SourcesStep], [RecognitionStep], [GesturesStep] —
 * and [WelcomeFooter], the step pill over one connected back / next pair.
 */
@Composable
fun WelcomeScreen(
    onNavidromeLogin: () -> Unit,
    onYouTubeLogin: () -> Unit,
    onDone: () -> Unit,
    viewModel: WelcomeViewModel = hiltViewModel()
) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    val permissionGate = rememberPermissionGate(
        onAudioGranted = viewModel::refreshLocal,
        requestOnStart = false,
        // The card explains music files and nothing else. Notifications are asked for on their
        // own by the app-wide gate once setup is done, rather than as a second, unexplained dialog
        // behind "Grant access".
        askNotifications = false
    )
    val pager = rememberPagerState(pageCount = { STEP_COUNT })
    val scope = rememberCoroutineScope()

    fun finish() {
        viewModel.finish()
        onDone()
    }

    fun goTo(step: Int) {
        scope.launch { pager.animateScrollToPage(step) }
    }

    Column(modifier = Modifier.fillMaxSize().staticPageGlow().safeDrawingPadding().padding(bottom = 8.dp)) {
        HorizontalPager(
            state = pager,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { page ->
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    // The sources' rows sit closer to the edge than the other steps' text.
                    .padding(horizontal = if (page == STEP_SOURCES) 16.dp else 24.dp)
                    .padding(top = 40.dp)
            ) {
                when (page) {
                    STEP_SOURCES -> SourcesStep(
                        status, permissionGate::request,
                        onNavidromeLogin, onYouTubeLogin, onImportedBackup = ::finish
                    )
                    STEP_RECOGNITION -> RecognitionStep(status.recognitionModel, viewModel::downloadRecognitionModel)
                    STEP_GESTURES -> GesturesStep()
                }
            }
        }

        val step = pager.currentPage
        WelcomeFooter(
            step = step,
            stepCount = STEP_COUNT,
            onBack = { if (step == STEP_SOURCES) finish() else goTo(step - 1) },
            onNext = { if (step == STEP_GESTURES) finish() else goTo(step + 1) },
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}
