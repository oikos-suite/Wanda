package com.wander.android.core.security

import android.content.SharedPreferences
import androidx.core.content.edit
import com.wander.android.core.network.HttpClientFactory
import com.wander.android.core.network.NetworkIdentity
import com.wander.android.data.sources.navidrome.home.HomeAddress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerializationException
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** The Navidrome server's home address, and the network it belongs to, beside its main one. */
internal class SecureHomeAddress(private val prefs: SharedPreferences) {

    private val _address = MutableStateFlow(read())

    /** Null when none is set, and always null when signed out. */
    val address: StateFlow<HomeAddress?> = _address.asStateFlow()

    fun set(home: HttpUrl, network: NetworkIdentity?) {
        prefs.edit {
            putString(KEY_NAVIDROME_HOME_URL, home.toString())
            if (network == null) {
                remove(KEY_NAVIDROME_HOME_NETWORK)
            } else {
                putString(KEY_NAVIDROME_HOME_NETWORK, HttpClientFactory.jsonConfig.encodeToString(network))
            }
        }
        reload()
    }

    fun clear() {
        prefs.edit {
            remove(KEY_NAVIDROME_HOME_URL)
            remove(KEY_NAVIDROME_HOME_NETWORK)
        }
        reload()
    }

    fun reload() {
        _address.value = read()
    }

    private fun read(): HomeAddress? {
        val main = prefs.getString(KEY_NAVIDROME_URL, null)?.toHttpUrlOrNull()
        val home = prefs.getString(KEY_NAVIDROME_HOME_URL, null)?.toHttpUrlOrNull()
        if (main == null || home == null) return null
        return HomeAddress(main, home, prefs.getString(KEY_NAVIDROME_HOME_NETWORK, null)?.let(::readNetwork))
    }

    /** One this version cannot read, out of another version's backup, has to be confirmed again. */
    private fun readNetwork(json: String): NetworkIdentity? = try {
        HttpClientFactory.jsonConfig.decodeFromString<NetworkIdentity>(json)
    } catch (_: SerializationException) {
        null
    }
}
