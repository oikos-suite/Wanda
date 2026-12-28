package com.wander.android.core.backup

import com.wander.android.R
import com.wander.android.core.network.UserFacingException
import com.wander.android.core.security.AgroVault
import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.agro.AgroGraphQl
import com.wander.android.data.sources.agro.AgroVaultApi
import com.wander.android.data.sources.agro.KolbxyzApi
import com.wander.android.data.sources.agro.enrolVaultKey
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What it takes to open the vault on this phone. */
internal enum class VaultLock {
    /** Nothing: its key is here. */
    OPEN,

    /** The account has a key, sealed under a passphrase or a [VaultCode]. */
    SEALED,

    /** It has none yet, and no passphrase to seal one under: that takes a new [VaultCode]. */
    NO_KEY
}

/**
 * Brings the account's vault key onto this phone, for one that was paired without it: by QR, by
 * device token or with a kolbxyz account, none of which can open anything.
 */
@Singleton
internal class VaultKeyring @Inject constructor(
    private val api: AgroVaultApi,
    private val graphQl: AgroGraphQl,
    private val kolbxyz: KolbxyzApi,
    private val secureStorage: SecureStorage
) {
    /**
     * @throws IOException when Agro cannot be asked, or when the account has a passphrase and no
     *   key: pairing once with that passphrase makes it, and it is what every other device tries.
     */
    suspend fun lock(): VaultLock = when {
        secureStorage.agroVaultKey != null -> VaultLock.OPEN
        envelope() != null -> VaultLock.SEALED
        kolbxyz.name().orThrow() != null -> VaultLock.NO_KEY
        else -> throw UserFacingException(R.string.reason_vault_no_account_key, "no key envelope")
    }

    /**
     * Opens the account's key with the passphrase or the code it is sealed under, which goes no
     * further than this call.
     *
     * @throws AgroVault.VaultException when [secret] does not open it.
     * @throws IOException when Agro cannot be asked, or no device has created a vault key yet.
     */
    suspend fun unlock(secret: String) = withContext(Dispatchers.Default) {
        val sealed = envelope() ?: throw UserFacingException(R.string.reason_vault_no_account_key, "no key envelope")
        secureStorage.agroVaultKey = try {
            AgroVault.unwrapWithPassphrase(secret, sealed.salt, sealed.wrapped)
        } catch (wrong: AgroVault.VaultException) {
            // As typed first: a passphrase can look like a code, and only the original opens it.
            val code = VaultCode.read(secret) ?: throw wrong
            AgroVault.unwrapWithPassphrase(code, sealed.salt, sealed.wrapped)
        }
    }

    /**
     * Makes the account's key, sealed under [code]. False when another device was first, and it is
     * then that key which has to be unlocked.
     *
     * @throws IOException when Agro cannot be asked.
     */
    suspend fun create(code: String): Boolean {
        val key = graphQl.enrolVaultKey(code).orThrow() ?: return false
        secureStorage.agroVaultKey = key
        return true
    }

    private suspend fun envelope() = api.keyEnvelope().orThrow()

    private fun <T> Result<T>.orThrow(): T = getOrElse { throw it as? IOException ?: IOException(it.message, it) }
}
