package mg.beef.app.feature.meal.data

import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewRatingPayload
import mg.beef.app.core.data.database.MealDetails
import mg.beef.app.core.data.database.MealDishEaterEntity
import mg.beef.app.core.data.database.NamedMealDish
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.data.database.RatingEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.feature.meal.domain.Criterion
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealFacts
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.MealPhoto
import mg.beef.app.feature.meal.domain.MealRating

fun MealDetails.toMeal(namedDishes: List<NamedMealDish>, context: MealContext) = Meal(
    id = meal.id,
    placeId = meal.placeId,
    placeName = placeName,
    eatenAt = meal.eatenAt.toLocalDateTime(),
    // Un mode inconnu de cette version se lit comme un repas sur place.
    mode = MealMode.entries.find { it.code == meal.mode } ?: MealMode.ON_SITE,
    selfId = context.selfId,
    people = participants.map { MealPerson(it.userId, it.name, it.hasRated) },
    dishes = namedDishes.map { it.toMealDish(eaters) },
    facts = MealFacts(meal.waitMinutes, meal.packagingFee, meal.deliveryFee, spotName),
    ratings = ratings.map { it.toRating(eaters) },
    pendingRating = context.pending.lastOrNull { it.kind == EntryKind.RATE_MEAL }?.toRating(context.selfId),
    photos = photos.sortedBy { it.id }.map { MealPhoto(it.id, it.thumbnailUrl, it.url, isSent = true) } +
        context.pending.filter { it.kind == EntryKind.ADD_PHOTO }.map { it.toPhoto(context.photoFile) },
    isSent = meal.revealsAt != null,
    isRevealed = meal.isRevealed,
    revealsAt = meal.revealsAt?.toLocalDateTime(),
    isRevealSeen = context.isRevealSeen
)

private fun NamedMealDish.toMealDish(eaters: List<MealDishEaterEntity>) = MealDish(
    id = dish.menuItemId,
    name = name,
    sizeLabel = dish.sizeLabel,
    price = dish.price,
    eaterIds = eaters.filter { it.menuItemId == dish.menuItemId }.map { it.userId }
)

private fun RatingEntity.toRating(eaters: List<MealDishEaterEntity>) = MealRating(
    userId = userId,
    tastes = eaters.filter { it.userId == userId }.mapNotNull { eater -> eater.taste?.let { eater.menuItemId to it } }
        .toMap(),
    scores = scoresOf(quantity, price, ambiance, welcome, service),
    comment = comment.orEmpty()
)

private fun OutboxEntity.toRating(selfId: String): MealRating {
    val written = BeefJson.decodeFromString<NewRatingPayload>(body)
    return MealRating(
        userId = selfId,
        tastes = written.tastes.mapNotNull { taste -> taste.score?.let { taste.menuItemId to it } }.toMap(),
        scores = with(written) { scoresOf(quantity, price, ambiance, welcome, service) },
        comment = written.comment.orEmpty()
    )
}

/** Dans l'ordre de [Criterion]. */
private fun scoresOf(vararg scores: Int?): Map<Criterion, Int> =
    Criterion.entries.zip(scores.asList()).mapNotNull { (criterion, score) -> score?.let { criterion to it } }.toMap()

private fun OutboxEntity.toPhoto(photoFile: (String) -> File): MealPhoto {
    val address = photoFile(subjectId).toURI().toString()
    return MealPhoto(subjectId, address, address, isSent = false)
}

private fun Long.toLocalDateTime(): LocalDateTime =
    LocalDateTime.ofInstant(Instant.ofEpochMilli(this), ZoneId.systemDefault())
