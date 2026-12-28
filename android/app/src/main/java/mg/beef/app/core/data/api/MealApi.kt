package mg.beef.app.core.data.api

/**
 * Un repas et ce que chacun y change. Le serveur rend le repas entier, parfois sous un autre identifiant que celui
 * demandé : il l'a alors réuni à un repas déjà ouvert.
 */
class MealApi(private val client: ApiClient) {
    suspend fun read(mealId: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId"), ::readData)

    suspend fun record(body: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals").post(body.toJsonBody()), ::readData)

    suspend fun rate(mealId: String, body: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId/rating").put(body.toJsonBody()), ::readData)

    suspend fun fillShare(mealId: String, body: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId/dishes").put(body.toJsonBody()), ::readData)

    /** « J'y étais » ou « Je n'y étais pas », pour soi seulement. */
    suspend fun setPresence(mealId: String, isPresent: Boolean): ApiResult<MealPayload> {
        val request = client.request("meals/$mealId/participation")
        return client.sendSignedIn(if (isPresent) request.put("".toJsonBody()) else request.delete(), ::readData)
    }

    suspend fun correct(mealId: String, body: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId").patch(body.toJsonBody()), ::readData)

    suspend fun delete(mealId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("meals/$mealId").delete()) { }
}
