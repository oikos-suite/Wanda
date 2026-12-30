package com.wander.android.data.sources.navidrome.home

import com.wander.android.core.network.LocalNetwork
import com.wander.android.core.network.LocalNetworks
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.HttpUrl

/** Which of the server's two addresses is in use, and why when it is not the home one. */
enum class HomeStatus { NOT_SET, UNCONFIRMED, AWAY, CHECKING, SILENT, IN_USE }

/** [network] is the recognised one, present while [status] is CHECKING, SILENT or IN_USE. */
data class HomeState(val status: HomeStatus, val address: HomeAddress? = null, val network: LocalNetwork? = null)

/** A request's URL at the home address, and the only network it may be sent on. */
data class HomeRoute(val url: HttpUrl, val network: LocalNetwork)

/**
 * Decides whether the home address is in use: the phone has to be on the network it was saved on,
 * and the server has to answer there without having been told who is asking.
 *
 * It is checked when the address is set, when the network changes, and when a request finds it
 * failing or silent, at most once every [RECHECK_GAP_MS]. Nothing runs on a timer, and without a
 * home address not even the network callback is registered.
 */
class HomeAddressChooser internal constructor(
    private val stored: StateFlow<HomeAddress?>,
    private val networks: LocalNetworks,
    private val probe: HomeProbe,
    scope: CoroutineScope,
    private val clock: () -> Long
) {
    private val _state = MutableStateFlow(initial(stored.value))
    val state: StateFlow<HomeState> = _state.asStateFlow()

    /** Whether the server can be expected to answer with no internet at all. */
    val mayAnswer: Boolean get() = state.value.status.let { it == HomeStatus.IN_USE || it == HomeStatus.CHECKING }

    private val lastCheck = AtomicLong(0L)
    private val rechecks =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    init {
        scope.launch { follow() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun follow() = stored
        .flatMapLatest { address ->
            if (address?.network == null) flowOf(address to null) else networks.changes.map { address to it }
        }
        .distinctUntilChanged()
        .collectLatest { (address, network) ->
            if (address?.network == null || network == null || !address.network.matches(network.identity)) {
                _state.value = if (address?.network == null) initial(address) else HomeState(HomeStatus.AWAY, address)
                return@collectLatest
            }
            _state.value = HomeState(HomeStatus.CHECKING, address, network)
            check(address, network)
            rechecks.collect { check(address, network) }
        }

    private suspend fun check(address: HomeAddress, network: LocalNetwork) {
        lastCheck.set(clock())
        val status = if (probe.answers(address.home)) HomeStatus.IN_USE else HomeStatus.SILENT
        _state.value = HomeState(status, address, network)
    }

    /**
     * Where to send [url] instead, or null to leave it alone. Waits for a check under way, which
     * only ever runs on what looks like the home network and is over in well under two seconds.
     */
    suspend fun route(url: HttpUrl): HomeRoute? {
        val address = stored.value
        val target = address?.toHome(url) ?: return null
        val now = if (state.value.status == HomeStatus.CHECKING) settled() else state.value
        if (now?.status == HomeStatus.SILENT) recheckIfDue()
        // An address replaced a moment ago has its own check still to come.
        return now?.takeIf { it.status == HomeStatus.IN_USE && it.address == address }?.network
            ?.let { HomeRoute(target, it) }
    }

    /** The state once the check under way has ended; null if that takes too long. */
    private suspend fun settled(): HomeState? = withTimeoutOrNull(SETTLE_MS) {
        state.first { it.status != HomeStatus.CHECKING }
    }

    /** Checks the address now stored whatever was last found; false if it did not come into use. */
    suspend fun confirm(): Boolean {
        if (state.value.status == HomeStatus.SILENT) rechecks.tryEmit(Unit)
        return withTimeoutOrNull(SETTLE_MS) {
            state.first { it.status == HomeStatus.IN_USE && it.address == stored.value }
        } != null
    }

    /** [route] failed: everything goes to the main address until a check says otherwise. */
    fun reportFailure(route: HomeRoute) {
        val current = state.value
        if (current.status != HomeStatus.IN_USE || current.network != route.network) return
        if (_state.compareAndSet(current, current.copy(status = HomeStatus.SILENT))) recheckIfDue()
    }

    private fun recheckIfDue() {
        val last = lastCheck.get()
        val now = clock()
        if (now - last >= RECHECK_GAP_MS && lastCheck.compareAndSet(last, now)) rechecks.tryEmit(Unit)
    }

    private fun initial(address: HomeAddress?) = HomeState(
        status = when {
            address == null -> HomeStatus.NOT_SET
            address.network == null -> HomeStatus.UNCONFIRMED
            else -> HomeStatus.CHECKING
        },
        address = address
    )

    private companion object {
        const val RECHECK_GAP_MS = 30_000L

        /** A little over the probe's own limit, so a check always has time to end. */
        const val SETTLE_MS = 2_000L
    }
}
