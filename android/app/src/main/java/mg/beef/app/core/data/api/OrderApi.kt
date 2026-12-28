package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import mg.beef.app.core.data.database.OrderEntity

@Serializable
data class OrderPayload(
    val id: String,
    val authorId: String,
    val placeId: String,
    val mode: String,
    val startedAt: String,
    val stoppedAt: String? = null,
    val isStopped: Boolean,
    val mealId: String? = null
) {
    fun toRow() = OrderEntity(
        id = id,
        authorId = authorId,
        placeId = placeId,
        mode = mode,
        startedAt = startedAt.toEpochMillis(),
        stoppedAt = stoppedAt?.toEpochMillis(),
        isStopped = isStopped,
        mealId = mealId
    )
}

@Serializable
data class NewOrderPayload(val id: String, val placeId: String, val mode: String, val startedAt: String)

/** Seules les heures changées sont écrites. Sert aussi à relire un arrêt en attente. */
@Serializable
data class OrderTimesPayload(val startedAt: String? = null, val stoppedAt: String? = null)

/** Le contrat exige `stoppedAt`, même nul pour une durée inconnue, alors que [BeefJson] n'écrit pas les nuls. */
fun stopBody(stoppedAt: Long?): String =
    JsonObject(mapOf("stoppedAt" to JsonPrimitive(stoppedAt?.toWireDate()))).toString()

/** Commandes de la bande. Le serveur peut répondre avec un autre identifiant : il a réuni deux départs. */
class OrderApi(private val client: ApiClient) {
    suspend fun start(body: String): ApiResult<OrderPayload> =
        client.sendSignedIn(client.request("orders").post(body.toJsonBody()), ::readData)

    suspend fun stop(orderId: String, body: String): ApiResult<OrderPayload> =
        client.sendSignedIn(client.request("orders/$orderId/stop").put(body.toJsonBody()), ::readData)

    suspend fun correct(orderId: String, body: String): ApiResult<OrderPayload> =
        client.sendSignedIn(client.request("orders/$orderId").patch(body.toJsonBody()), ::readData)

    suspend fun abandon(orderId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("orders/$orderId").delete()) { }
}
