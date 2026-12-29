package com.wander.android

import android.net.Uri
import com.wander.android.data.repository.AccountLanguage
import com.wander.android.ui.navigation.DeepLinkRouter
import com.wander.android.ui.navigation.SYNC_SETTINGS
import com.wander.android.ui.screens.settings.AgroPairingController
import com.wander.android.ui.screens.settings.AgroPairingState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The end of a kolbxyz sign-in: the browser opens `wanda://agro` with a code to trade.
 *
 * In a scope of its own, not the activity's: the code works once, and turning the phone while it
 * was being traded would have lost it.
 */
@Singleton
internal class KolbxyzReturn @Inject constructor(
    private val pairing: AgroPairingController,
    private val deepLinkRouter: DeepLinkRouter,
    private val language: AccountLanguage
) {
    private val scope = CoroutineScope(Dispatchers.Main.immediate + SupervisorJob())

    fun open(uri: Uri) {
        val state = uri.getQueryParameter("state") ?: return
        // The dialog that opened the browser is still up, unless Android ended the app meanwhile.
        val dialogIsUp = pairing.state.value is AgroPairingState.InBrowser
        scope.launch {
            val answered = pairing.finishKolbxyz(uri.getQueryParameter("code"), state, uri.getQueryParameter("error"))
            if (answered && pairing.state.value is AgroPairingState.Paired) language.arrived()
            if (answered && !dialogIsUp) deepLinkRouter.request(SYNC_SETTINGS)
        }
    }
}
