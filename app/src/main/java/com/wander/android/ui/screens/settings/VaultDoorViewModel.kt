package com.wander.android.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.R
import com.wander.android.core.backup.VaultCode
import com.wander.android.core.backup.VaultKeyring
import com.wander.android.core.backup.VaultLock
import com.wander.android.core.network.userReason
import com.wander.android.core.security.AgroVault
import com.wander.android.core.text.UiText
import com.wander.android.core.text.uiText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Where opening the vault on this phone stands. */
internal sealed interface VaultDoor {
    /** Asking Agro whether the account has a key yet. */
    data object Looking : VaultDoor

    data class Sealed(val busy: Boolean = false, val failure: UiText? = null) : VaultDoor

    /** The account's first key: [code] opens it from now on, once it has been written down. */
    data class NewCode(val code: String, val busy: Boolean = false, val failure: UiText? = null) : VaultDoor

    /** It could not be asked, or something else has to be done first. */
    data class Stuck(val reason: UiText) : VaultDoor

    data object Open : VaultDoor
}

/**
 * Opening the vault: with the passphrase or the code it was sealed under, or by making the
 * account's first code. Neither goes further than the call that uses it.
 */
@HiltViewModel
internal class VaultDoorViewModel @Inject constructor(private val keyring: VaultKeyring) : ViewModel() {
    private val _door = MutableStateFlow<VaultDoor>(VaultDoor.Looking)
    val door: StateFlow<VaultDoor> = _door.asStateFlow()

    /** Does nothing while a code is shown: another one would replace what is being written down. */
    fun look() {
        if (_door.value is VaultDoor.NewCode) return
        _door.value = VaultDoor.Looking
        attempt(onFailure = { VaultDoor.Stuck(it) }) {
            when (keyring.lock()) {
                VaultLock.OPEN -> VaultDoor.Open
                VaultLock.SEALED -> VaultDoor.Sealed()
                VaultLock.NO_KEY -> VaultDoor.NewCode(VaultCode.new())
            }
        }
    }

    fun unlock(secret: String) {
        if ((_door.value as? VaultDoor.Sealed)?.busy != false) return
        _door.value = VaultDoor.Sealed(busy = true)
        attempt(onFailure = { VaultDoor.Sealed(failure = it) }) {
            keyring.unlock(secret)
            VaultDoor.Open
        }
    }

    /** The code is written down, so it can become the one that opens the vault. */
    fun keepCode() {
        val shown = _door.value as? VaultDoor.NewCode ?: return
        if (shown.busy) return
        _door.value = shown.copy(busy = true, failure = null)
        attempt(onFailure = { shown.copy(failure = it) }) {
            // Another phone made the account's key meanwhile, so it takes that one's code.
            if (keyring.create(shown.code)) VaultDoor.Open else VaultDoor.Sealed()
        }
    }

    private fun attempt(onFailure: (UiText) -> VaultDoor, step: suspend () -> VaultDoor) {
        viewModelScope.launch {
            _door.value = try {
                step()
            } catch (_: AgroVault.VaultException) {
                onFailure(uiText(R.string.vault_unlock_wrong))
            } catch (e: IOException) {
                onFailure(e.userReason())
            }
        }
    }
}
