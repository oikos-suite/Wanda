package com.wander.android.data.sources.agro

import com.wander.android.core.network.HttpClientFactory
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Whether a server hands signing in over to a kolbxyz account, and where that account is looked after. */
internal data class KolbxyzConfig(val enabled: Boolean, val accountUrl: String?)

/** Who a sign-in turned out to be: the key their things are filed under, and this device's token. */
internal class KolbxyzArrival(val username: String, val token: String)

/** What an Agro answers about signing in with kolbxyz. See `docs/dev/architecture/kolbxyz-sign-in.md`. */
@Singleton
internal class KolbxyzApi @Inject constructor(
    private val client: HttpClient,
    private val graphQl: AgroGraphQl
) {
    /**
     * Whether [server] signs in with kolbxyz. Asked before anybody is signed in.
     *
     * A server from before this existed answers with its dashboard or a 404, and both mean no. One
     * that is out of reach or in trouble is a failure: it said nothing either way.
     */
    suspend fun config(server: String): Result<KolbxyzConfig> = answerOf {
        val response = client.get("$server/api/v1/kolbxyz/config")
        if (!response.status.isSuccess() && response.status != HttpStatusCode.NotFound) {
            throw AgroAuthError.of(response.status.value, serverMessage = null)
        }
        val answer = response.json()
        KolbxyzConfig(
            enabled = answer?.bool("enabled") ?: false,
            accountUrl = answer?.str("account")?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
        )
    }

    /** Trades what the browser came back with for this device's token. [verifier] proves who asked. */
    suspend fun trade(server: String, code: String, verifier: String): Result<KolbxyzArrival> = answerOf {
        val response = client.post("$server/api/v1/kolbxyz/wanda/token") {
            contentType(ContentType.Application.Json)
            setBody(
                buildJsonObject {
                    put("code", code)
                    put("verifier", verifier)
                }.toString()
            )
        }
        val answer = response.json()
        if (!response.status.isSuccess()) {
            // These routes refuse with a code and no sentence, so there is none to show.
            throw AgroAuthError.of(response.status.value, serverMessage = null, code = answer?.str("error"))
        }
        KolbxyzArrival(
            username = answer?.str("username") ?: throw incomplete("username"),
            token = answer.str("token") ?: throw incomplete("token")
        )
    }

    /** The kolbxyz name of whoever is signed in, or null for an account the server keeps itself. */
    suspend fun name(): Result<String?> {
        val answer = graphQl.execute("query KolbxyzSignIn { kolbxyzSignIn { linkedTo } }", buildJsonObject { })
        if (AgroGraphQl.isUnknownFieldError(answer, "kolbxyzSignIn")) return Result.success(null)
        return answer.map { it.obj("kolbxyzSignIn")?.str("linkedTo") }
    }

    private fun incomplete(what: String) =
        AgroAuthError.Server(serverMessage = null, diagnostic = "The sign-in arrived without a $what")

    private suspend fun <T> answerOf(ask: suspend () -> T): Result<T> = withContext(Dispatchers.IO) {
        runCatching { ask() }.recoverCatching { throw AgroAuthError.from(it) }
    }

    /** The answer as an object, or null for a page or an empty body. */
    private suspend fun HttpResponse.json(): JsonObject? = try {
        HttpClientFactory.jsonConfig.parseToJsonElement(bodyAsText()) as? JsonObject
    } catch (_: SerializationException) {
        null
    }
}
