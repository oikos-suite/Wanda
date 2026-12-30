package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.ErrorKind
import com.wander.android.core.network.LocalNetworks
import com.wander.android.core.network.errorKind
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.navidrome.SubsonicApiClient
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import okhttp3.HttpUrl

/** What saving a home address came to. It is stored whichever it is. */
enum class HomeSaved { IN_USE, NOT_ANSWERING, ACCOUNT_REFUSED }

/** Adds, changes and removes the home address of the server somebody is signed in to. */
class HomeAddressSettings @Inject constructor(
    private val secureStorage: SecureStorage,
    private val networks: LocalNetworks,
    private val probe: HomeProbe,
    private val chooser: HomeAddressChooser,
    private val apiClient: SubsonicApiClient
) {
    private val store get() = secureStorage.homeAddress

    val state: StateFlow<HomeState> = chooser.state

    /** The address of the server signed in to, which [HomeAddress.parse] compares with. */
    val mainAddress: String get() = secureStorage.navidromeServerUrl

    /**
     * Stores [home], and ties it to the network the phone is on if a music server answers there.
     * One that does not answer keeps the network it was tied to before, if it is the same address,
     * so opening the setting away from home and saving it again undoes nothing.
     */
    suspend fun save(home: HttpUrl): HomeSaved {
        val network = networks.current()?.takeIf { probe.answers(home) && networks.current() == it }
        val known = store.address.value?.takeIf { it.home == home }?.network
        store.set(home, network?.identity ?: known)
        return when {
            network == null || !chooser.confirm() -> HomeSaved.NOT_ANSWERING
            refusesAccount() -> HomeSaved.ACCOUNT_REFUSED.also { store.set(home, null) }
            else -> HomeSaved.IN_USE
        }
    }

    /** Another music server at that address would refuse everything the app asks once at home. */
    private suspend fun refusesAccount(): Boolean =
        apiClient.ping().exceptionOrNull()?.errorKind() == ErrorKind.AUTH && state.value.status == HomeStatus.IN_USE

    fun remove() = store.clear()
}
