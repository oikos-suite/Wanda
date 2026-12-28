package com.wander.android.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The pairing dialog's side of signing in with kolbxyz; `KolbxyzReturn` has the other end. */
@HiltViewModel
internal class KolbxyzPairingViewModel @Inject constructor(
    private val pairing: AgroPairingController
) : ViewModel() {
    val offer: StateFlow<KolbxyzOffer> = pairing.kolbxyzOffer

    fun ask() {
        viewModelScope.launch { pairing.askForKolbxyz() }
    }

    /** The address to open in the browser, or null when [server] is not one. */
    fun start(server: String): String? = pairing.startKolbxyz(server)

    fun cancel() = pairing.reset()
}
