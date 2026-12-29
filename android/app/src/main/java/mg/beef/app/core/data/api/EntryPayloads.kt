package mg.beef.app.core.data.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class NewDishesPayload(val items: List<NewDishPayload>)

@Serializable
data class NewDishPayload(
    val id: String,
    val name: String,
    val category: String,
    /** Déjà en JSON : le contrat exige `price`, même nul, alors que [BeefJson] n'écrit pas les valeurs nulles. */
    val sizes: List<JsonObject>,
    val ingredients: String? = null,
    val section: String? = null,
    val tags: List<String> = emptyList(),
    val note: String? = null
)

@Serializable
data class NewMealPayload(
    val id: String,
    val placeId: String,
    val eatenAt: String,
    val mode: String,
    val proofType: String,
    val waitMinutes: Int? = null,
    val packagingFee: Long? = null,
    val deliveryFee: Long? = null,
    val eatenAtPlaceId: String? = null,
    val participants: List<NewParticipantPayload>,
    val orderId: String? = null
)

@Serializable
data class NewParticipantPayload(val id: String, val dishes: List<DishChoicePayload>)

/**
 * Plat d'une personne, avec sa taille et le prix vu au moment du repas. [sharedWith] : ceux qui mangent dans la même
 * assiette. À l'envoi, un champ absent laisse le partage comme il est.
 */
@Serializable
data class DishChoicePayload(
    val menuItemId: String,
    val sizeLabel: String? = null,
    val price: Long? = null,
    val sharedWith: List<String>? = null
)

/** Tous les plats d'une personne. Sans [userId], les miens. */
@Serializable
data class SharePayload(val dishes: List<DishChoicePayload>, val userId: String? = null)

@Serializable
data class NewRatingPayload(
    val tastes: List<TastePayload>,
    val quantity: Int? = null,
    val price: Int? = null,
    val ambiance: Int? = null,
    val welcome: Int? = null,
    val service: Int? = null,
    val comment: String? = null
)

/** Autorisation d'envoyer une photo à Cloudinary, valable une heure. */
@Serializable
data class UploadTicket(val uploadUrl: String, val fields: Map<String, String>)

/** Réponse de Cloudinary : sa signature prouve au serveur que la photo est arrivée. */
@Serializable
data class UploadReceipt(
    @SerialName("public_id") val publicId: String,
    val version: Long,
    val format: String,
    val signature: String
)

@Serializable
data class PhotoDeclarationPayload(val publicId: String, val version: Long, val format: String, val signature: String)

/** Ce que notre serveur demande pour croire à un envoi, prêt à partir. */
fun UploadReceipt.toDeclaration(): String =
    BeefJson.encodeToString(PhotoDeclarationPayload(publicId, version, format, signature))

@Serializable
data class NewOutingPayload(val id: String, val plannedAt: String, val placeId: String? = null)

@Serializable
data class OutingAnswerPayload(val answer: String)

@Serializable
data class OutingMealPayload(val mealId: String)
