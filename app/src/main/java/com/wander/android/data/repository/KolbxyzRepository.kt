package com.wander.android.data.repository

import com.wander.android.core.security.SecureStorage
import com.wander.android.data.sources.agro.AgroAuthError
import com.wander.android.data.sources.agro.KolbxyzApi
import javax.inject.Inject
import javax.inject.Singleton

/** Somebody's kolbxyz account, as far as Wanda needs it: their name, and where they change it. */
internal data class KolbxyzPerson(val name: String, val accountUrl: String)

/**
 * Who is signed in, for a server that signs in with kolbxyz. The name and the picture belong to
 * that account: Wanda shows them and never edits them.
 */
@Singleton
internal class KolbxyzRepository @Inject constructor(
    private val api: KolbxyzApi,
    private val secureStorage: SecureStorage
) {
    /** Null for an account the server keeps itself. */
    suspend fun name(): Result<String?> = api.name()

    /** Null for an account the server keeps itself. */
    suspend fun me(): Result<KolbxyzPerson?> = api.name().mapCatching { name ->
        if (name == null) return@mapCatching null
        val account = api.config(secureStorage.agroServerUrl).getOrThrow().accountUrl
            ?: throw AgroAuthError.Server(serverMessage = null, diagnostic = "The server names no account address")
        KolbxyzPerson(name, "$account/#you")
    }
}
