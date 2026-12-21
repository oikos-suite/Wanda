package com.wander.android.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.R
import com.wander.android.core.network.ErrorKind
import com.wander.android.core.network.errorKind
import com.wander.android.core.network.userReason
import com.wander.android.core.security.SecureStorage
import com.wander.android.core.text.UiText
import com.wander.android.core.text.uiText
import com.wander.android.data.sources.agro.AgroSessionApi
import com.wander.android.data.sources.navidrome.NavidromeSource
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.ConnectException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NavidromeLoginState(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val isConnecting: Boolean = false,
    val error: UiText? = null,
    val isSignedIn: Boolean = false
) {
    val canSubmit: Boolean
        get() = !isConnecting && serverUrl.isNotBlank() &&
            username.isNotBlank() && password.isNotBlank()
}

@HiltViewModel
class NavidromeLoginViewModel @Inject constructor(
    private val navidromeSource: NavidromeSource,
    private val secureStorage: SecureStorage,
    private val sessionApi: AgroSessionApi
) : ViewModel() {

    private val _state = MutableStateFlow(NavidromeLoginState())
    val state: StateFlow<NavidromeLoginState> = _state.asStateFlow()

    init {
        prefillFromAgro()
    }

    /**
     * With Agro settings sync on, the address and username another device already signed in with
     * are filled in here. The password is not synced — Agro carries no credentials — so it is still
     * typed once per device, which is why only the two fields are touched.
     */
    private fun prefillFromAgro() {
        if (!secureStorage.agroSyncSettings.value) return
        viewModelScope.launch {
            val synced = sessionApi.syncedSettings().getOrNull() ?: return@launch
            _state.update { current ->
                current.copy(
                    serverUrl = current.serverUrl.ifBlank { synced.serverUrl.orEmpty() },
                    username = current.username.ifBlank { synced.serverUsername.orEmpty() }
                )
            }
        }
    }

    fun onServerUrlChange(value: String) = _state.update { it.copy(serverUrl = value, error = null) }
    fun onUsernameChange(value: String) = _state.update { it.copy(username = value, error = null) }
    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    /**
     * Credentials are validated with a `ping` before being stored, so a wrong password fails
     * here with a message rather than silently producing an empty library.
     */
    fun signIn() {
        val current = _state.value
        if (!current.canSubmit) return

        viewModelScope.launch {
            _state.update { it.copy(isConnecting = true, error = null) }
            navidromeSource.login(
                url = current.serverUrl.withScheme(),
                username = current.username,
                password = current.password
            ).fold(
                onSuccess = {
                    _state.update { it.copy(isConnecting = false, isSignedIn = true) }
                    // Publish the address so the other devices stop asking for it. Best-effort:
                    // a sync failure must not make a successful sign-in look broken.
                    if (secureStorage.agroSyncSettings.value) {
                        launch {
                            sessionApi.pushSyncedSettings(
                                serverUrl = current.serverUrl.withScheme(),
                                serverUsername = current.username
                            )
                        }
                    }
                },
                onFailure = { cause ->
                    _state.update {
                        it.copy(isConnecting = false, error = cause.signInReason())
                    }
                }
            )
        }
    }
}

/** Users type "music.example.com"; assume HTTPS rather than silently downgrading. */
private fun String.withScheme(): String =
    if (startsWith("http://") || startsWith("https://")) trim() else "https://${trim()}"

/** While signing in, a refusal is about what was just typed rather than an old session. */
private fun Throwable.signInReason(): UiText = when {
    this is UnknownHostException -> uiText(R.string.login_server_not_found)
    this is ConnectException -> uiText(R.string.login_server_silent)
    this is SSLException -> uiText(R.string.login_certificate_rejected)
    errorKind() == ErrorKind.AUTH -> uiText(R.string.login_refused)
    else -> userReason()
}
