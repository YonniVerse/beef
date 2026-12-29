package mg.beef.app.feature.meal.domain

import java.time.LocalDateTime

enum class Criterion { QUANTITY, PRICE, AMBIANCE, WELCOME, SERVICE }

/** Le serveur refuse une note à qui il manque un critère, ou qui en a un de trop. */
val MealMode.criteria: List<Criterion>
    get() = when (this) {
        MealMode.ON_SITE -> listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.AMBIANCE, Criterion.WELCOME)
        MealMode.TAKEAWAY, MealMode.DELIVERY -> listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.SERVICE)
    }

/** [sharedWith] : les autres personnes qui mangent dans la même assiette. Vide, chacun a la sienne. */
data class MealDish(
    val id: String,
    val name: String,
    val sizeLabel: String? = null,
    val price: Long? = null,
    val sharedWith: List<String> = emptyList()
)

/**
 * [filledById] a saisi ses plats : personne si nul, elle-même si sa part est confirmée.
 * [isSharePending] : ses plats viennent d'être choisis ici et ne sont pas encore partis.
 */
data class MealPerson(
    val id: String,
    val name: String,
    val hasRated: Boolean = false,
    val filledById: String? = null,
    val dishes: List<MealDish> = emptyList(),
    val isSharePending: Boolean = false
)

/** [full] est une adresse qui expire ; [thumbnail] reste valable. Les deux désignent la copie locale avant l'envoi. */
data class MealPhoto(
    val id: String,
    val thumbnail: String,
    val full: String,
    val authorId: String,
    val isSent: Boolean = true
)

/** Note d'une personne : le goût par plat, le reste pour le repas. */
data class MealRating(
    val userId: String,
    val tastes: Map<String, Int>,
    val scores: Map<Criterion, Int>,
    val comment: String = ""
)

/** Ce qui m'attend dans un repas. Je choisis mes plats, puis je note, et alors seulement je vois les autres notes. */
enum class MealStage { TO_FILL, TO_RATE, WAITING, REVEALED }

/**
 * [ratings] ne contient que ce que le serveur accepte de montrer. [pendingRating] est ma note pas encore envoyée.
 * [gain] manque si le téléphone ne sait pas ce que le repas a ajouté.
 */
data class Meal(
    val id: String,
    val authorId: String,
    val placeId: String,
    val placeName: String,
    val eatenAt: LocalDateTime,
    val mode: MealMode,
    val selfId: String,
    val people: List<MealPerson>,
    val extras: MealExtras = MealExtras(),
    val spotName: String? = null,
    val ratings: List<MealRating> = emptyList(),
    val pendingRating: MealRating? = null,
    val photos: List<MealPhoto> = emptyList(),
    val isSent: Boolean = true,
    val isRevealed: Boolean = false,
    val revealsAt: LocalDateTime? = null,
    val isRevealSeen: Boolean = false,
    val gain: MealGain? = null
) {
    val self: MealPerson? get() = people.find { it.id == selfId }
    val myDishes: List<MealDish> get() = self?.dishes.orEmpty()
    val myRating: MealRating? get() = pendingRating ?: ratings.find { it.userId == selfId }

    /** Mes plats dont le goût manque encore. */
    val dishesToRate: List<MealDish> get() = myDishes.filter { it.id !in myRating?.tastes.orEmpty() }

    /** Le serveur ne montre rien à qui n'a pas tout noté, et ma note doit lui être parvenue. */
    val stage: MealStage
        get() = when {
            self != null && myDishes.isEmpty() -> MealStage.TO_FILL
            self != null && dishesToRate.isNotEmpty() -> MealStage.TO_RATE
            isRevealed && pendingRating == null -> MealStage.REVEALED
            else -> MealStage.WAITING
        }

    val missingRaters: List<MealPerson> get() = people.filter { !it.hasRated && it.id != selfId }
}
