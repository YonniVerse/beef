package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import mg.beef.app.core.data.database.CrewEntity
import mg.beef.app.core.data.database.CrewMemberEntity
import mg.beef.app.core.data.database.CrewWithMembers

@Serializable
data class Envelope<T>(val data: T)

@Serializable
data class ErrorPayload(
    val code: String? = null,
    val errors: JsonObject? = null,
    val placeId: String? = null,
    val menuItemId: String? = null
) {
    val existingId: String? get() = menuItemId ?: placeId

    /** Une saisie invalide n'a pas de code dans le contrat, mais la liste de ses erreurs. */
    val refusalCode: String? get() = code ?: errors?.let { "invalid" }
}

@Serializable
data class GoogleSignInPayload(val idToken: String)

@Serializable
data class SessionPayload(val token: String, val user: PersonPayload)

@Serializable
data class PersonPayload(val id: String, val name: String, val avatarUrl: String? = null)

@Serializable
data class NewCrewPayload(val id: String, val name: String)

@Serializable
data class InviteCodePayload(val code: String)

@Serializable
data class CrewPayload(
    val id: String,
    val name: String,
    val inviteCode: String,
    val isReady: Boolean,
    val members: List<PersonPayload>,
    val createdAt: String = "",
    val creatorId: String? = null
) {
    fun toRows() = CrewWithMembers(
        CrewEntity(id, name, inviteCode, isReady, createdAt, creatorId),
        members.mapIndexed { rank, member -> CrewMemberEntity(id, member.id, member.name, member.avatarUrl, rank) }
    )
}
