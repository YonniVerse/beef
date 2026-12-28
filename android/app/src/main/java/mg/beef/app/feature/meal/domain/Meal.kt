package mg.beef.app.feature.meal.domain

import java.time.LocalDateTime

enum class Criterion { QUANTITY, PRICE, AMBIANCE, WELCOME, SERVICE }

/** Le serveur refuse une note à qui il manque un critère, ou qui en a un de trop. */
val MealMode.criteria: List<Criterion>
    get() = when (this) {
        MealMode.ON_SITE -> listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.AMBIANCE, Criterion.WELCOME)
        MealMode.TAKEAWAY, MealMode.DELIVERY -> listOf(Criterion.QUANTITY, Criterion.PRICE, Criterion.SERVICE)
    }

data class MealPerson(val id: String, val name: String, val hasRated: Boolean)

data class MealDish(
    val id: String,
    val name: String,
    val sizeLabel: String?,
    val price: Long?,
    val eaterIds: List<String>
)

/** [full] est une adresse qui expire ; [thumbnail] reste valable. Les deux désignent la copie locale avant l'envoi. */
data class MealPhoto(val id: String, val thumbnail: String, val full: String, val isSent: Boolean)

data class MealFacts(
    val waitMinutes: Int? = null,
    val packagingFee: Long? = null,
    val deliveryFee: Long? = null,
    val spotName: String? = null
)

/** Note d'une personne : le goût par plat, le reste pour le repas. */
data class MealRating(
    val userId: String,
    val tastes: Map<String, Int>,
    val scores: Map<Criterion, Int>,
    val comment: String = ""
)

enum class MealStage { TO_RATE, WAITING, REVEALED }

/** [ratings] ne contient que ce que le serveur accepte de montrer, plus [pendingRating], ma note pas encore envoyée. */
data class Meal(
    val id: String,
    val placeId: String,
    val placeName: String,
    val eatenAt: LocalDateTime,
    val mode: MealMode,
    val selfId: String,
    val people: List<MealPerson>,
    val dishes: List<MealDish>,
    val facts: MealFacts = MealFacts(),
    val ratings: List<MealRating> = emptyList(),
    val pendingRating: MealRating? = null,
    val photos: List<MealPhoto> = emptyList(),
    val isSent: Boolean = true,
    val isRevealed: Boolean = false,
    val revealsAt: LocalDateTime? = null,
    val isRevealSeen: Boolean = false
) {
    val isMine: Boolean get() = people.any { it.id == selfId }
    val myRating: MealRating? get() = pendingRating ?: ratings.find { it.userId == selfId }
    val myDishes: List<MealDish> get() = dishes.filter { selfId in it.eaterIds }

    /** Le serveur ne montre rien à qui n'a pas noté, et ma note doit lui être parvenue. */
    val stage: MealStage
        get() = when {
            isMine && myRating == null -> MealStage.TO_RATE
            isRevealed && pendingRating == null -> MealStage.REVEALED
            else -> MealStage.WAITING
        }

    /** Une note se corrige jusqu'à la révélation. */
    val canCorrectRating: Boolean get() = isMine && myRating != null && !isRevealed

    val missingRaters: List<MealPerson> get() = people.filter { !it.hasRated && it.id != selfId }
}
