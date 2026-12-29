package com.wander.android.data.sources.agro

import com.wander.android.core.security.PendingSignIn
import com.wander.android.core.security.SecureStorage
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Signed in: the name of the kolbxyz account, and what the server calls this device. */
internal class SignedIn(val name: String, val petname: String?)

/**
 * Signing in with kolbxyz: out through the browser, where the passkey is, and back.
 *
 * The way back is `wanda://agro`, which another app can claim and any page can open. So it carries
 * nothing that signs anybody in: only a code, worth something to whoever holds the secret whose
 * hash went out (PKCE, RFC 7636), and the state this phone sent, without which it is ignored. An
 * https address checked by Android would only cover one domain, and anybody can host an Agro.
 */
@Singleton
internal class KolbxyzSignIn @Inject constructor(
    private val api: KolbxyzApi,
    private val pairing: AgroPairingCoordinator,
    private val secureStorage: SecureStorage
) {
    private val random = SecureRandom()

    /**
     * The address to open in the browser, or null when [server] is not one. Whatever was under way
     * before is forgotten. The page that opens speaks the language Wanda is in.
     */
    fun begin(server: String, device: String): String? {
        val address = pairing.normalizeServerUrl(server) ?: return null
        val started = PendingSignIn(address, verifier = secret(), state = secret())
        secureStorage.pendingSignIn.value = started
        val challenge = base64Url(MessageDigest.getInstance("SHA-256").digest(started.verifier.toByteArray()))
        return "$address/api/v1/kolbxyz/wanda?challenge=$challenge&state=${started.state}" +
            "&device=${URLEncoder.encode(device, "UTF-8")}&lang=${Locale.getDefault().language}"
    }

    /**
     * The sign-in that [state] answers, once: it is forgotten here. Null when it answers nothing this
     * phone asked, and the sign-in under way then goes on waiting for its own.
     */
    fun take(state: String): PendingSignIn? = secureStorage.pendingSignIn.value
        ?.takeIf { MessageDigest.isEqual(it.state.toByteArray(), state.toByteArray()) }
        ?.also { forget() }

    /** Signs in with what the browser came back with for [started]: a [code] or an [error]. */
    suspend fun finish(started: PendingSignIn, code: String?, error: String?): Result<SignedIn> = when {
        error == CANCELLED -> Result.failure(AgroAuthError.Cancelled())
        code.isNullOrBlank() -> Result.failure(AgroAuthError.StartAgain("Came back without a code"))
        else -> api.trade(started.server, code, started.verifier).mapCatching { arrival ->
            val petname = pairing.pairWithToken(started.server, arrival.username, arrival.token).getOrThrow()
            SignedIn(name = api.name().getOrNull() ?: arrival.username, petname = petname)
        }
    }

    fun forget() {
        secureStorage.pendingSignIn.value = null
    }

    /** 256 bits, as RFC 7636 recommends for a verifier. */
    private fun secret(): String = base64Url(ByteArray(SECRET_BYTES).also(random::nextBytes))

    private fun base64Url(bytes: ByteArray): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

    private companion object {
        const val SECRET_BYTES = 32
        const val CANCELLED = "cancelled"
    }
}
