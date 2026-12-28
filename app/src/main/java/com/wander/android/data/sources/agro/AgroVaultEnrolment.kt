package com.wander.android.data.sources.agro

import com.wander.android.core.security.AgroVault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Makes the account's vault key and leaves the server a copy sealed under [secret], which it never
 * sees. An account has one key, so only the first device to ask gets to make it.
 *
 * Null when another was first: that device's key is the account's, and this one was thrown away. A
 * device that went on using it would seal backups nobody else could open.
 */
internal suspend fun AgroGraphQl.enrolVaultKey(secret: String): Result<ByteArray?> = withContext(Dispatchers.Default) {
    val vaultKey = AgroVault.newVaultKey()
    val salt = AgroVault.newSalt()
    val wrappingKey = AgroVault.deriveWrappingKey(secret, salt)
    val wrapped = try {
        AgroVault.wrapKey(vaultKey, wrappingKey)
    } finally {
        AgroVault.wipe(wrappingKey)
    }
    execute(
        """
        mutation EnrolVaultKey(${'$'}userId: String!, ${'$'}vaultSalt: String!, ${'$'}vaultKeyWrapped: String!) {
            enrolVaultKey(userId: ${'$'}userId, vaultSalt: ${'$'}vaultSalt, vaultKeyWrapped: ${'$'}vaultKeyWrapped)
        }
        """.trimIndent(),
        buildJsonObject {
            put("userId", userId)
            put("vaultSalt", salt.joinToString("") { "%02x".format(it) })
            put("vaultKeyWrapped", wrapped)
        }
    ).map { answer -> vaultKey.takeIf { answer.bool("enrolVaultKey") } }
}
