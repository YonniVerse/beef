package mg.beef.app.core.data.api

class OutingApi(private val client: ApiClient) {
    suspend fun add(body: String): ApiResult<OutingPayload> =
        client.sendSignedIn(client.request("outings").post(body.toJsonBody()), ::readData)

    suspend fun change(outingId: String, body: String): ApiResult<OutingPayload> =
        client.sendSignedIn(client.request("outings/$outingId").patch(body.toJsonBody()), ::readData)

    suspend fun answer(outingId: String, body: String): ApiResult<OutingPayload> =
        client.sendSignedIn(client.request("outings/$outingId/answer").put(body.toJsonBody()), ::readData)

    suspend fun linkMeal(outingId: String, body: String): ApiResult<OutingPayload> =
        client.sendSignedIn(client.request("outings/$outingId/meal").put(body.toJsonBody()), ::readData)

    suspend fun delete(outingId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("outings/$outingId").delete()) { }
}
