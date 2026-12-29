package mg.beef.app.feature.meal.domain

private const val MINIMUM_PEOPLE = 2

/** Limite du serveur pour un repas. */
const val MAX_PHOTOS = 20

/** Photos qu'on peut encore ajouter à un repas. Seules les personnes présentes en ajoutent. */
fun photoRoom(isPresent: Boolean, photoCount: Int): Int =
    if (isPresent) (MAX_PHOTOS - photoCount).coerceAtLeast(0) else 0

val Meal.photoRoom: Int get() = photoRoom(self != null, photos.size)

/** Qui saisit le repas y était. */
val MealDraft.photoRoom: Int get() = photoRoom(isPresent = true, photoIds.size)

/**
 * Ce que le serveur accepterait, d'après ce qu'il nous a envoyé. L'app n'en montre pas plus, mais lui seul décide :
 * quelqu'un a pu agir entre-temps.
 */
fun Meal.canFill(personId: String): Boolean {
    val person = people.find { it.id == personId } ?: return false
    val isConfirmed = person.filledById == person.id
    return when {
        self == null -> false

        personId != selfId -> !isRevealed && !isConfirmed

        // Après la révélation, seulement une part jamais confirmée. Tant qu'elle n'est pas partie, elle se reprend.
        else -> !isRevealed || !isConfirmed || person.isSharePending
    }
}

/** Remettre ma part à « rien de saisi ». */
val Meal.canClearShare: Boolean get() = self?.filledById != null && !isRevealed && myRating == null

/** Une note se corrige jusqu'à la révélation. */
val Meal.canCorrectRating: Boolean get() = stage == MealStage.WAITING && self != null && !isRevealed

val Meal.canJoin: Boolean get() = self == null && isSent && !isRevealed

val Meal.canLeave: Boolean
    get() = self != null && isSent && !isRevealed && people.size > MINIMUM_PEOPLE && selfId !in contributorIds()

val Meal.canDelete: Boolean get() = authorId == selfId && (contributorIds() - selfId).isEmpty()

/** Ont choisi des plats, pour elles ou pour un autre, noté ou ajouté une photo. */
private fun Meal.contributorIds(): Set<String> {
    val raterIds = people.filter { it.hasRated }.map { it.id } + listOfNotNull(myRating?.userId)
    return (people.mapNotNull { it.filledById } + raterIds + photos.map { it.authorId }).toSet()
}
