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

/** Appels décrits dans `backend/openapi.yaml`. Une session refusée est oubliée ici, pour tous les appels. */
class BeefApi(
    baseUrl: String,
    private val client: OkHttpClient,
    private val tokens: TokenStore,
    private val ioDispatcher: CoroutineDispatcher
) {
    private val baseUrl = baseUrl.toHttpUrl()

    suspend fun signIn(idToken: String): ApiResult<SessionPayload> {
        val body = BeefJson.encodeToString(GoogleSignInPayload(idToken))
        return send(request("auth/google").post(body.toJsonBody())) { BeefJson.decodeFromString(it) }
    }

    suspend fun closeSession(token: String): ApiResult<Unit> = send(request("auth/session").delete(), token) { }

    /** [newToken] sert pendant la connexion, avant que la session ne soit gardée. */
    suspend fun currentCrew(newToken: String? = null): ApiResult<CrewPayload> {
        val request = request("crews/current")
        return if (newToken == null) sendSignedIn(request, ::readCrew) else send(request, newToken, ::readCrew)
    }

    suspend fun createCrew(crew: NewCrewPayload): ApiResult<CrewPayload> =
        sendSignedIn(request("crews").post(BeefJson.encodeToString(crew).toJsonBody()), ::readCrew)

    suspend fun joinCrew(code: String): ApiResult<CrewPayload> {
        val body = BeefJson.encodeToString(InviteCodePayload(code))
        return sendSignedIn(request("crews/join").post(body.toJsonBody()), ::readCrew)
    }

    suspend fun sync(cursor: String?): ApiResult<SyncPayload> =
        sendSignedIn(request("sync") { cursor?.let { addQueryParameter("cursor", it) } }) {
            BeefJson.decodeFromString(it)
        }

    /** [body] vient de la file, tel qu'il a été écrit. Seul le lieu rendu par l'API prouve l'envoi. */
    suspend fun addPlace(body: String): ApiResult<PlacePayload> =
        sendSignedIn(request("places").post(body.toJsonBody())) {
            BeefJson.decodeFromString<Envelope<PlacePayload>>(it).data
        }

    private fun request(path: String, complete: HttpUrl.Builder.() -> Unit = {}): Request.Builder =
        Request.Builder().url(baseUrl.newBuilder().addPathSegments(path).apply(complete).build())
            .header("Accept", "application/json")

    private suspend fun <T> sendSignedIn(request: Request.Builder, read: (String) -> T): ApiResult<T> {
        val token = tokens.current() ?: return ApiResult.Unauthenticated
        return send(request, token, read).also { if (it is ApiResult.Unauthenticated) tokens.forget(token) }
    }

    private suspend fun <T> send(request: Request.Builder, token: String? = null, read: (String) -> T): ApiResult<T> =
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

private fun String.toJsonBody() = toRequestBody(JsonType)

private fun readCrew(json: String): CrewPayload = BeefJson.decodeFromString<Envelope<CrewPayload>>(json).data

private fun <T> Response.toResult(read: (String) -> T): ApiResult<T> = when {
    isSuccessful -> ApiResult.Success(read(body.string()))
    code == TOO_MANY_REQUESTS -> ApiResult.Unavailable(Outage.THROTTLED, retryAfter())
    code == REQUEST_TIMEOUT || code >= FIRST_SERVER_ERROR -> ApiResult.Unavailable(Outage.SERVER, retryAfter())
    else -> toRefusal()
}

/** Un hébergeur ou un relais peut répondre à la place de l'API : sans notre erreur en JSON, rien n'est définitif. */
private fun Response.toRefusal(): ApiResult<Nothing> {
    val refusalCode = readRefusalCode()
    return when {
        refusalCode == null -> ApiResult.Unavailable(Outage.SERVER, retryAfter())
        code == UNAUTHORIZED -> ApiResult.Unauthenticated
        else -> ApiResult.Refused(refusalCode)
    }
}

private fun Response.retryAfter() = header("Retry-After")?.toLongOrNull()?.seconds

private fun Response.readRefusalCode(): String? = try {
    BeefJson.decodeFromString<ErrorPayload>(body.string()).refusalCode
} catch (_: SerializationException) {
    null
}
