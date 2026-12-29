package mg.beef.app.core.data.api

import kotlinx.serialization.Serializable
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.MealEntity
import mg.beef.app.core.data.database.MealParticipantEntity
import mg.beef.app.core.data.database.MealRows
import mg.beef.app.core.data.database.PhotoEntity
import mg.beef.app.core.data.database.RatingEntity

@Serializable
data class MealPayload(
    val id: String,
    val authorId: String,
    val placeId: String,
    val eatenAt: String,
    val mode: String,
    val proofType: String,
    val waitMinutes: Int? = null,
    val packagingFee: Long? = null,
    val deliveryFee: Long? = null,
    val eatenAtPlaceId: String? = null,
    val participants: List<ParticipantPayload>,
    val isRevealed: Boolean,
    val revealsAt: String,
    val ratedUserIds: List<String>,
    val ratings: List<RatingPayload>,
    val photos: List<PhotoPayload>
) {
    fun toRows() = MealRows(
        meal = MealEntity(
            id,
            authorId,
            placeId,
            eatenAt.toEpochMillis(),
            mode,
            proofType,
            waitMinutes,
            packagingFee,
            deliveryFee,
            eatenAtPlaceId,
            isRevealed,
            revealsAt.toEpochMillis()
        ),
        participants = participants.map {
            MealParticipantEntity(id, it.id, it.name, it.avatarUrl, hasRated = it.id in ratedUserIds, it.filledById)
        },
        eaters = participants.flatMap { person ->
            person.dishes.map { dish ->
                val taste = tasteOf(dish.menuItemId, person.id)
                val companions = dish.sharedWith.orEmpty()
                MealDishEaterEntity(id, dish.menuItemId, person.id, dish.sizeLabel, dish.price, taste, companions)
            }
        },
        ratings = ratings.map { it.toRow(id) },
        photos = photos.map { it.toRow(id) }
    )

    private fun tasteOf(menuItemId: String, userId: String): Int? =
        ratings.find { it.userId == userId }?.tastes?.find { it.menuItemId == menuItemId }?.score
}

/** [filledById] a saisi ses plats : personne si nul, elle-même si sa part est confirmée. */
@Serializable
data class ParticipantPayload(
    val id: String,
    val name: String,
    val avatarUrl: String? = null,
    val filledById: String? = null,
    val dishes: List<DishChoicePayload>
)

@Serializable
data class TastePayload(val menuItemId: String, val score: Int? = null)

@Serializable
data class RatingPayload(
    val userId: String,
    val tastes: List<TastePayload>,
    val quantity: Int? = null,
    val price: Int? = null,
    val ambiance: Int? = null,
    val welcome: Int? = null,
    val service: Int? = null,
    val comment: String? = null
) {
    fun toRow(mealId: String) = RatingEntity(mealId, userId, quantity, price, ambiance, welcome, service, comment)
}

@Serializable
data class PhotoPayload(val id: String, val authorId: String, val thumbnailUrl: String, val url: String) {
    fun toRow(mealId: String) = PhotoEntity(id, mealId, authorId, thumbnailUrl, url)
}
