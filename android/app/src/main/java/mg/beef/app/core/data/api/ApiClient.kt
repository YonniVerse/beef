package mg.beef.app.core.data.api

import java.io.IOException
import java.io.InterruptedIOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import mg.beef.app.core.data.session.TokenStore
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.coroutines.executeAsync

private const val UNAUTHORIZED = 401
private const val REQUEST_TIMEOUT = 408
private const val TOO_MANY_REQUESTS = 429
private const val FIRST_SERVER_ERROR = 500
private val JsonType = "application/json".toMediaType()

/** Le serveur gagne des champs avant l'application : un champ inconnu est ignoré. */
val BeefJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** Envoie une demande et lit la réponse. Une session refusée est oubliée ici, pour tous les appels. */
class ApiClient(
    baseUrl: String,
    private val client: OkHttpClient,
    private val tokens: TokenStore,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val baseUrl = baseUrl.toHttpUrl()

    fun request(path: String, complete: HttpUrl.Builder.() -> Unit = {}): Request.Builder =
        Request.Builder().url(baseUrl.newBuilder().addPathSegments(path).apply(complete).build())
            .header("Accept", "application/json")

    suspend fun <T> sendSignedIn(request: Request.Builder, read: (String) -> T): ApiResult<T> {
        val token = tokens.current() ?: return ApiResult.Unauthenticated
        return send(request, token, read).also { if (it is ApiResult.Unauthenticated) tokens.forget(token) }
    }

    suspend fun <T> send(request: Request.Builder, token: String? = null, read: (String) -> T): ApiResult<T> =
        withContext(ioDispatcher) {
            token?.let { request.header("Authorization", "Bearer $it") }
            try {
                client.newCall(request.build()).executeAsync().use { it.toResult(read) }
            } catch (_: InterruptedIOException) {
                // Délai dépassé : le réseau est là, le serveur ne répond pas.
                ApiResult.Unavailable(Outage.SERVER)
            } catch (_: IOException) {
                ApiResult.Unavailable(Outage.OFFLINE)
            } catch (_: SerializationException) {
                ApiResult.Unavailable(Outage.SERVER)
            }
        }
}

fun String.toJsonBody() = toRequestBody(JsonType)

private fun <T> Response.toResult(read: (String) -> T): ApiResult<T> = when {
    isSuccessful -> ApiResult.Success(read(body.string()))
    code == TOO_MANY_REQUESTS -> ApiResult.Unavailable(Outage.THROTTLED, retryAfter())
    code == REQUEST_TIMEOUT || code >= FIRST_SERVER_ERROR -> ApiResult.Unavailable(Outage.SERVER, retryAfter())
    else -> toRefusal()
}

/** Un hébergeur ou un relais peut répondre à la place de l'API : sans notre erreur en JSON, rien n'est définitif. */
private fun Response.toRefusal(): ApiResult<Nothing> {
    val error = readError()
    val refusalCode = error?.refusalCode
    return when {
        refusalCode == null -> ApiResult.Unavailable(Outage.SERVER, retryAfter())
        code == UNAUTHORIZED -> ApiResult.Unauthenticated
        else -> ApiResult.Refused(refusalCode, error.existingId)
    }
}

private fun Response.retryAfter() = header("Retry-After")?.toLongOrNull()?.seconds

private fun Response.readError(): ErrorPayload? = try {
    BeefJson.decodeFromString<ErrorPayload>(body.string())
} catch (_: SerializationException) {
    null
}
