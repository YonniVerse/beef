package mg.beef.app.core.data.api

import okhttp3.Request

/**
 * Envoi des saisies. Un `body` vient de la file, tel qu'il a été écrit. Seul ce que l'API renvoie prouve l'envoi : une
 * réussite illisible laisse la saisie dans la file.
 */
class EntryApi(private val client: ApiClient) {
    suspend fun addPlace(body: String): ApiResult<PlacePayload> = client.sendSignedIn(post("places", body), ::readData)

    suspend fun addDish(placeId: String, body: String): ApiResult<List<MenuItemPayload>> =
        client.sendSignedIn(post("places/$placeId/menu-items", body), ::readData)

    suspend fun correctDish(dishId: String, body: String): ApiResult<MenuItemPayload> =
        client.sendSignedIn(client.request("menu-items/$dishId").patch(body.toJsonBody()), ::readData)

    suspend fun recordMeal(body: String): ApiResult<MealPayload> = client.sendSignedIn(post("meals", body), ::readData)

    suspend fun rateMeal(mealId: String, body: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId/rating").put(body.toJsonBody()), ::readData)

    suspend fun authorizePhoto(mealId: String): ApiResult<UploadTicket> =
        client.sendSignedIn(post("meals/$mealId/photos/signature", body = ""), ::readData)

    suspend fun declarePhoto(mealId: String, receipt: UploadReceipt): ApiResult<PhotoPayload> {
        val proof = PhotoDeclarationPayload(receipt.publicId, receipt.version, receipt.format, receipt.signature)
        return client.sendSignedIn(post("meals/$mealId/photos", BeefJson.encodeToString(proof)), ::readData)
    }

    suspend fun meal(mealId: String): ApiResult<MealPayload> =
        client.sendSignedIn(client.request("meals/$mealId"), ::readData)

    private fun post(path: String, body: String): Request.Builder = client.request(path).post(body.toJsonBody())
}

private inline fun <reified T> readData(json: String): T = BeefJson.decodeFromString<Envelope<T>>(json).data
