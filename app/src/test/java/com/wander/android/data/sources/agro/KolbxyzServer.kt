package com.wander.android.data.sources.agro

import com.wander.android.core.security.FakeSharedPreferences
import com.wander.android.core.security.IdentityKeyManager
import com.wander.android.core.security.SecureStorage
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * An Agro that signs in with kolbxyz, for the tests: what each address answers, and what it was
 * asked. The answers are those of `src/kolbxyz` in the Agro repository.
 */
internal class KolbxyzServer {
    val storage = SecureStorage(FakeSharedPreferences())
    val asked = mutableListOf<Pair<String, JsonObject>>()

    var config: Pair<HttpStatusCode, String> =
        HttpStatusCode.OK to """{"enabled":true,"account":"https://account.kolbxyz.xyz"}"""
    var token: Pair<HttpStatusCode, String> = HttpStatusCode.OK to signedIn()

    /** What `kolbxyzSignIn` answers; null for a server from before it existed. */
    var linkedTo: String? = "Kolb"
    var knowsKolbxyz = true
    var envelope = "null"
    var enrolled = true
    var registers = true

    private val client = HttpClient(
        MockEngine { request ->
            val body = (request.body as? TextContent)?.text?.let { Json.parseToJsonElement(it).jsonObject }
            asked += request.url.toString() to (body ?: JsonObject(emptyMap()))
            val (status, answer) = when (request.url.encodedPath) {
                "/api/v1/kolbxyz/config" -> config
                "/api/v1/kolbxyz/wanda/token", "/api/v1/login" -> token
                "/graphql" -> graphQl(body?.str("query").orEmpty())
                else -> HttpStatusCode.NotFound to ""
            }
            respond(answer, status)
        }
    )

    val graphQl = AgroGraphQl(client, storage)
    val registrar = AgroNodeRegistrar(graphQl, storage, IdentityKeyManager(storage))

    // Only when asked for: [NoContext] needs Android's own classes, so the tests that sign in run
    // under Robolectric and the rest do not have to.
    val login by lazy { AgroLogin(client, storage, NoContext) }
    val pairing by lazy { AgroPairingCoordinator(login, graphQl, storage, registrar) }
    val api = KolbxyzApi(client, graphQl)
    val signIn by lazy { KolbxyzSignIn(api, pairing, storage) }

    fun askedOf(path: String): List<JsonObject> = asked.filter { path in it.first }.map { it.second }

    private fun graphQl(query: String): Pair<HttpStatusCode, String> = HttpStatusCode.OK to when {
        "registerNode" in query && !registers -> """{"errors":[{"message":"no room"}]}"""
        "registerNode" in query ->
            """{"data":{"registerNode":{"petname":"Pixel 9","capabilities":["vault.backups","vault.keyEnvelope"]}}}"""
        "kolbxyzSignIn" in query && !knowsKolbxyz ->
            """{"errors":[{"message":"Unknown field \"kolbxyzSignIn\" on type \"Query\"."}]}"""
        "kolbxyzSignIn" in query ->
            """{"data":{"kolbxyzSignIn":{"linkedTo":${linkedTo?.let { "\"$it\"" }}}}}"""
        "vaultKeyEnvelope" in query -> """{"data":{"vaultKeyEnvelope":$envelope}}"""
        "enrolVaultKey" in query -> """{"data":{"enrolVaultKey":$enrolled}}"""
        else -> """{"data":{}}"""
    }

    companion object {
        const val ADDRESS = "https://agro.test"

        fun signedIn(username: String = "kolb", token: String = "token-${System.nanoTime()}") =
            """{"username":"$username","role":"member","token":"$token","vaultSalt":null,"vaultKeyWrapped":null}"""
    }
}
