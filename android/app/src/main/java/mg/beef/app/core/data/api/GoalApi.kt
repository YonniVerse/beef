package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable

/**
 * Création ou changement d'un objectif. Un nombre de sorties porte [target], [period] et [isWholeCrewRequired] ; une
 * carte à goûter porte [placeId]. Un changement n'envoie ni [id] ni [type], qui ne changent pas.
 */
@Serializable
data class GoalBody(
    val id: String? = null,
    val type: String? = null,
    val target: Int? = null,
    val period: String? = null,
    val isWholeCrewRequired: Boolean? = null,
    val placeId: String? = null
)

/** Objectifs de la bande. Tout membre les crée, les change et les retire. */
class GoalApi(private val client: ApiClient) {
    suspend fun add(body: String): ApiResult<GoalPayload> =
        client.sendSignedIn(client.request("goals").post(body.toJsonBody()), ::readData)

    suspend fun change(goalId: String, body: String): ApiResult<GoalPayload> =
        client.sendSignedIn(client.request("goals/$goalId").patch(body.toJsonBody()), ::readData)

    suspend fun remove(goalId: String): ApiResult<Unit> =
        client.sendSignedIn(client.request("goals/$goalId").delete()) { }
}
