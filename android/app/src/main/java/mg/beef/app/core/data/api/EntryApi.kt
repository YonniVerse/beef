package mg.beef.app.core.data.api

import okhttp3.Request

/**
 * Envoi des saisies. Un `body` vient de la file, tel qu'il a été écrit. Seul ce que l'API renvoie prouve l'envoi : une
 * réussite illisible laisse la saisie dans la file.
 */
class EntryApi(private val client: ApiClient) {
    val meals = MealApi(client)
    val orders = OrderApi(client)
    val outings = OutingApi(client)
    val goals = GoalApi(client)
    val profile = ProfileApi(client)

    suspend fun addPlace(body: String): ApiResult<PlacePayload> = client.sendSignedIn(post("places", body), ::readData)

    suspend fun correctPlace(placeId: String, body: String): ApiResult<PlacePayload> =
        client.sendSignedIn(client.request("places/$placeId").patch(body.toJsonBody()), ::readData)

    suspend fun setFavorite(placeId: String, isFavorite: Boolean): ApiResult<Unit> {
        val request = client.request("places/$placeId/favorite")
        return client.sendSignedIn(if (isFavorite) request.put("".toJsonBody()) else request.delete()) { }
    }

    suspend fun addDish(placeId: String, body: String): ApiResult<List<MenuItemPayload>> =
        client.sendSignedIn(post("places/$placeId/menu-items", body), ::readData)

    suspend fun correctDish(dishId: String, body: String): ApiResult<MenuItemPayload> =
        client.sendSignedIn(client.request("menu-items/$dishId").patch(body.toJsonBody()), ::readData)

    suspend fun authorizePhoto(mealId: String): ApiResult<UploadTicket> =
        client.sendSignedIn(post("meals/$mealId/photos/signature", body = ""), ::readData)

    suspend fun declarePhoto(mealId: String, receipt: UploadReceipt): ApiResult<PhotoPayload> {
        val proof = PhotoDeclarationPayload(receipt.publicId, receipt.version, receipt.format, receipt.signature)
        return client.sendSignedIn(post("meals/$mealId/photos", BeefJson.encodeToString(proof)), ::readData)
    }

    suspend fun deletePhoto(photoId: String): ApiResult<Unit> = client.sendSignedIn(
        client.request("photos/$photoId").delete()
    ) {}

    private fun post(path: String, body: String): Request.Builder = client.request(path).post(body.toJsonBody())
}

/** Les réponses qui portent un seul objet le rangent sous `data`. */
inline fun <reified T> readData(json: String): T = BeefJson.decodeFromString<Envelope<T>>(json).data
