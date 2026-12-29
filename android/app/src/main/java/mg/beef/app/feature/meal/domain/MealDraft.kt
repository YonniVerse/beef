package mg.beef.app.feature.meal.domain

import kotlinx.serialization.Serializable
import mg.beef.app.feature.place.domain.GeoPoint

private const val MINIMUM_PEOPLE = 2

/** Au-delà, le serveur refuse l'attente. */
const val MAX_WAIT_MINUTES = 600

private const val AT_PLACE_METERS = 150.0

/** Au-delà, une position approximative ne prouve plus rien. */
private const val WORST_ACCURACY_METERS = 100

/** Mêmes valeurs que le serveur. */
enum class MealMode(val code: String) {
    ON_SITE("on_site"),
    TAKEAWAY("takeaway"),
    DELIVERY("delivery");

    /** Une livraison arrive souvent chez quelqu'un : sa position n'est ni demandée ni envoyée. */
    val acceptsPosition: Boolean get() = this != DELIVERY
}

enum class ProofType(val code: String) { POSITION("position"), PHOTO("photo") }

/** Facultatif et hors place seulement. Montants en ariary. */
@Serializable
data class MealExtras(
    val waitMinutes: Int? = null,
    val packagingFee: Long? = null,
    val deliveryFee: Long? = null,
    val spotId: String? = null
) {
    fun allowedFor(mode: MealMode) = when (mode) {
        MealMode.ON_SITE -> MealExtras()
        MealMode.TAKEAWAY -> copy(deliveryFee = null)
        MealMode.DELIVERY -> this
    }
}

enum class MealProblem { NO_PLACE, IN_FUTURE, NOT_ENOUGH_PEOPLE, NO_PROOF }

/**
 * Repas en cours de saisie. [shares] donne les plats par personne : les miens si je veux, un autre pour dépanner.
 * [provenPlaceId] est le lieu où la position a été vérifiée ; elle-même n'est pas gardée.
 */
@Serializable
data class MealDraft(
    val id: String,
    val authorId: String,
    val eatenAt: Long,
    val placeId: String? = null,
    val mode: MealMode = MealMode.ON_SITE,
    val participantIds: Set<String> = setOf(authorId),
    val shares: Map<String, List<DishChoice>> = emptyMap(),
    val extras: MealExtras = MealExtras(),
    val provenPlaceId: String? = null,
    val photoIds: List<String> = emptyList(),
    /** Commande dont le repas prend la suite. */
    val orderId: String? = null,
    /** Sortie à clore avec ce repas. */
    val outingId: String? = null
) {
    val isPositionProven: Boolean get() = mode.acceptsPosition && placeId != null && provenPlaceId == placeId

    /** La position d'abord ; une photo sinon, et toujours pour une livraison. */
    val proof: ProofType?
        get() = when {
            isPositionProven -> ProofType.POSITION
            photoIds.isNotEmpty() -> ProofType.PHOTO
            else -> null
        }

    /** Les plats choisis appartiennent à la carte du lieu : ils partent avec lui. */
    fun at(newPlaceId: String) = if (newPlaceId == placeId) this else copy(placeId = newPlaceId, shares = emptyMap())

    fun togglePerson(id: String): MealDraft = when (id) {
        authorId -> this

        in participantIds -> copy(
            participantIds = participantIds - id,
            shares = (shares - id).mapValues {
                it.value.without(id)
            }
        )

        else -> copy(participantIds = participantIds + id)
    }

    fun shareOf(personId: String): List<DishChoice> = shares[personId].orEmpty()

    fun withShare(personId: String, dishes: List<DishChoice>) =
        copy(shares = if (dishes.isEmpty()) shares - personId else shares + (personId to dishes))

    /** Où, quand et avec qui. */
    fun findCircumstanceProblem(now: Long): MealProblem? = when {
        placeId == null -> MealProblem.NO_PLACE
        eatenAt > now -> MealProblem.IN_FUTURE
        participantIds.size < MINIMUM_PEOPLE -> MealProblem.NOT_ENOUGH_PEOPLE
        else -> null
    }

    /** Premier obstacle à l'enregistrement, dans l'ordre de la saisie. */
    fun findProblem(now: Long): MealProblem? =
        findCircumstanceProblem(now) ?: MealProblem.NO_PROOF.takeIf { proof == null }

    /** Un membre a pu partir depuis que le brouillon est gardé. */
    fun keepOnly(memberIds: Set<String>): MealDraft {
        val gone = participantIds - memberIds - authorId
        return gone.fold(this) { draft, id -> draft.togglePerson(id) }
    }
}

/** La position trouvée tombe-t-elle sur [place], en comptant l'erreur du téléphone ? */
fun isAtPlace(position: GeoPoint, accuracyMeters: Int, place: GeoPoint): Boolean =
    position.metersTo(place) <= AT_PLACE_METERS + accuracyMeters.coerceAtMost(WORST_ACCURACY_METERS)
