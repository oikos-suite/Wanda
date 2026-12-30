package com.wander.android.ui.screens.settings

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wander.android.core.network.userReason
import com.wander.android.core.text.UiText
import com.wander.android.data.sources.navidrome.home.HomeAddress
import com.wander.android.data.sources.navidrome.home.HomeAddressSettings
import com.wander.android.data.sources.navidrome.home.HomeSaved
import com.wander.android.data.sources.navidrome.home.HomeState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The home address being typed. [saved] is set once it is stored but cannot be used yet. */
@Immutable
internal data class HomeAddressEditor(
    val text: String,
    val canRemove: Boolean,
    val isSaving: Boolean = false,
    val error: UiText? = null,
    val saved: HomeSaved? = null
)

/** Backs the "Home address" row of the Connections page and the dialog it opens. */
@HiltViewModel
internal class HomeAddressViewModel @Inject constructor(
    private val settings: HomeAddressSettings
) : ViewModel() {

    val home: StateFlow<HomeState> = settings.state

    private val _editor = MutableStateFlow<HomeAddressEditor?>(null)

    /** Null while the dialog is closed. */
    val editor: StateFlow<HomeAddressEditor?> = _editor.asStateFlow()

    fun open() {
        val current = home.value.address?.home?.shown()
        _editor.value = HomeAddressEditor(text = current.orEmpty(), canRemove = current != null)
    }

    fun close() {
        _editor.value = null
    }

    fun onTextChange(text: String) = _editor.update { it?.copy(text = text, error = null) }

    fun save() {
        val current = _editor.value?.takeIf { !it.isSaving } ?: return
        val address = HomeAddress.parse(current.text, settings.mainAddress).getOrElse { cause ->
            _editor.update { it?.copy(error = cause.userReason()) }
            return
        }
        _editor.update { it?.copy(isSaving = true, error = null) }
        viewModelScope.launch {
            val saved = settings.save(address)
            _editor.update { if (saved == HomeSaved.IN_USE) null else it?.copy(isSaving = false, saved = saved) }
        }
    }

    fun remove() {
        settings.remove()
        close()
    }
}
