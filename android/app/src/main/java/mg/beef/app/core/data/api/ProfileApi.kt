package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable
import mg.beef.app.core.data.database.NotificationEntity
import mg.beef.app.core.data.database.ProfileEntity

@Serializable
data class NotificationPayload(
    val id: String,
    val type: String,
    val subjectId: String,
    val actorId: String? = null,
    val occurredAt: String,
    val isRead: Boolean
) {
    fun toRow() = NotificationEntity(id, type, subjectId, actorId, occurredAt.toEpochMillis(), isRead)
}

/** Les chiffres se recomptent sur le téléphone, et l'adresse électronique n'a pas à y être gardée. */
@Serializable
data class ProfilePayload(
    val id: String,
    val name: String,
    val mutedTopics: List<String>,
    val avatarUrl: String? = null
) {
    fun toRow() = ProfileEntity(mutedTopics)
}

@Serializable
data class LastReadPayload(val lastId: String)

@Serializable
data class NamePayload(val name: String)

@Serializable
data class TopicPayload(val topic: String, val isEnabled: Boolean)

@Serializable
data class DevicePayload(val installationId: String)

/** Mon nom, ma photo, mes goûts, mes réglages et mes notifications : aucune route ne prend d'identifiant de compte. */
class ProfileApi(private val client: ApiClient) {
    suspend fun read(): ApiResult<ProfilePayload> = client.sendSignedIn(client.request("profile"), ::readData)

    suspend fun rename(body: String): ApiResult<ProfilePayload> =
        client.sendSignedIn(client.request("profile").patch(body.toJsonBody()), ::readData)

    suspend fun authorizePhoto(): ApiResult<UploadTicket> =
        client.sendSignedIn(client.request("profile/photo/signature").post("".toJsonBody()), ::readData)

    suspend fun declarePhoto(receipt: UploadReceipt): ApiResult<ProfilePayload> =
        client.sendSignedIn(client.request("profile/photo").put(receipt.toDeclaration().toJsonBody()), ::readData)

    suspend fun removePhoto(): ApiResult<ProfilePayload> =
        client.sendSignedIn(client.request("profile/photo").delete(), ::readData)

    suspend fun switchTopic(body: String): ApiResult<ProfilePayload> =
        client.sendSignedIn(client.request("profile/notifications").put(body.toJsonBody()), ::readData)

    /** Remplace toutes mes réponses. Peut se rejouer. */
    suspend fun saveTastes(body: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("profile/tastes").put(body.toJsonBody())) { }

    /** Rattache ce téléphone à la session, qui l'emporte en se fermant. Peut se rejouer. */
    suspend fun registerDevice(installationId: String): ApiResult<Unit> {
        val body = BeefJson.encodeToString(DevicePayload(installationId)).toJsonBody()
        return client.sendSignedIn(client.request("devices/current").put(body)) { }
    }

    suspend fun markRead(notificationId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("notifications/$notificationId/read").put("".toJsonBody())) { }

    /** Tout ce qui est arrivé jusqu'à celle que [body] désigne, comprise. */
    suspend fun markReadUpTo(body: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("notifications/read").put(body.toJsonBody())) { }
}
