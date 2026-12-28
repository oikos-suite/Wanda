package com.wander.android.ui.screens.social

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.network.userMessageRes
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.repository.KolbxyzPerson
import com.wander.android.data.repository.KolbxyzRepository
import com.wander.android.data.repository.SocialRepository
import com.wander.android.data.sources.agro.AgroProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Your own page.
 *
 * [username] is empty when no Agro server is paired, which is a real state rather than an error:
 * the screen still exists, because listening statistics are local and are about you whether or not
 * anyone else can see them.
 */
@Immutable
internal data class MyProfileUiState(
    val username: String = "",
    val profile: AgroProfile? = null,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    /** A @StringRes saying what went wrong, or null. Never an exception's own text. */
    val error: Int? = null,
    /** Set when the name and picture are those of a kolbxyz account, which are changed there. */
    val kolbxyz: KolbxyzPerson? = null,
    val friendCount: Int = 0,
    /** Whether the QR sheet is open; [friendCode] is null while one is being minted. */
    val showingCode: Boolean = false,
    val friendCode: String? = null,
    val friendCodeError: Int? = null
) {
    val isPaired: Boolean get() = username.isNotBlank()

    /** What people look you up by: your kolbxyz name, or your username where there is none. */
    val handle: String get() = kolbxyz?.name ?: username
}

@HiltViewModel
internal class MyProfileViewModel @Inject constructor(
    private val repository: SocialRepository,
    private val kolbxyz: KolbxyzRepository,
    secureStorage: SecureStorage
) : ViewModel() {

    private val _state = MutableStateFlow(MyProfileUiState(username = secureStorage.agroUsername))
    val state: StateFlow<MyProfileUiState> = _state.asStateFlow()

    init {
        if (_state.value.isPaired) load()
        viewModelScope.launch {
            repository.friends.collect { friends -> _state.value = _state.value.copy(friendCount = friends.size) }
        }
    }

    /**
     * Opens or closes the QR sheet. The panel inside mints a code as it appears and revokes it as it
     * goes, so closing needs nothing more here.
     */
    fun showCode(showing: Boolean) {
        _state.value = _state.value.copy(showingCode = showing, friendCode = null, friendCodeError = null)
    }

    fun refreshFriendCode() {
        _state.value = _state.value.copy(friendCode = null, friendCodeError = null)
        viewModelScope.launch {
            repository.createFriendCode()
                .onSuccess { minted -> _state.value = _state.value.copy(friendCode = minted.code) }
                .onFailure { error -> _state.value = _state.value.copy(friendCodeError = error.userMessageRes()) }
        }
    }

    fun revokeFriendCode() {
        viewModelScope.launch { repository.revokeFriendCode() }
    }

    fun load() {
        val username = _state.value.username
        if (username.isBlank()) return
        _state.value = _state.value.copy(isLoading = true, error = null)
        viewModelScope.launch {
            // Both or neither: which fields can be edited depends on whose name it is.
            kolbxyz.me().mapCatching { person -> person to repository.profile(username).getOrThrow() }.fold(
                onSuccess = { (person, profile) ->
                    _state.value = _state.value.copy(kolbxyz = person, profile = profile, isLoading = false)
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        isLoading = false,
                        error = error.userMessageRes()
                    )
                }
            )
        }
    }

    /**
     * Saves the display name and bio, or the bio alone when the name is a kolbxyz account's.
     *
     * `updateProfile` has existed on the repository since profiles did and had no caller at all,
     * so display name, bio and avatar were fields the server stored and the app could never set.
     * Reloaded afterwards rather than assumed: the server trims and bounds both, and showing what
     * was typed instead of what was stored would misreport what other people see.
     */
    fun save(displayName: String, bio: String) {
        if (!_state.value.isPaired) return
        _state.value = _state.value.copy(isSaving = true, error = null)
        viewModelScope.launch {
            repository.updateProfile(
                displayName = displayName.trim().takeIf { it.isNotBlank() && _state.value.kolbxyz == null },
                bio = bio.trim().takeIf { it.isNotBlank() },
                // Left alone: this screen edits the two fields it shows, and passing null for a
                // field the user did not touch must not be read as "clear it".
                avatarUrl = _state.value.profile?.avatarUrl.takeIf { _state.value.kolbxyz == null }
            ).fold(
                onSuccess = {
                    _state.value = _state.value.copy(isSaving = false)
                    load()
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        isSaving = false,
                        error = error.userMessageRes()
                    )
                }
            )
        }
    }
}
