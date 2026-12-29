package mg.beef.app.feature.profile.domain

import kotlinx.coroutines.flow.Flow

@JvmInline
value class PersonName private constructor(val value: String) {
    companion object {
        const val MAX_LENGTH = 40

        /** Rend `null` pour un nom vide ou trop long, une fois les espaces en trop retirés comme le fait le serveur. */
        fun parse(typed: String): PersonName? =
            typed.trim().replace(Regex("\\s+"), " ").takeIf { it.length in 1..MAX_LENGTH }?.let(::PersonName)
    }
}

/**
 * Types que le serveur cesse vraiment de créer une fois coupés. Le rappel de la veille n'y est pas : l'app ne le
 * programme pas, son réglage n'aurait aucun effet.
 */
enum class NotificationTopic(val code: String) {
    MEALS_TO_RATE("meals_to_rate"),
    RATINGS_REVEALED("ratings_revealed"),
    OUTINGS("outings"),
    GOALS("goals"),
    MEMBERS("members"),
    PHOTOS("photos")
}

data class PersonFigures(val mealCount: Int, val dishCount: Int, val photoCount: Int)

/** [photo] : une photo du repas où il a été noté, ou du lieu. */
data class FavoriteDish(
    val name: String,
    val placeName: String,
    val taste: Int,
    val mealId: String,
    val photo: String?
) {
    companion object {
        /** En dessous, le plat le mieux noté n'est pas encore un plat qu'on aime. */
        const val MINIMUM_TASTE = 4
    }
}

data class CrewFigures(val mealCount: Int, val dishCount: Int, val placeCount: Int, val photoCount: Int)

interface ProfileRepository {
    /** Vide tant que le serveur n'a pas donné les réglages une première fois. */
    val mutedTopics: Flow<Set<NotificationTopic>?>

    val crewFigures: Flow<CrewFigures>

    fun figuresOf(personId: String): Flow<PersonFigures>

    /** Vide tant que rien n'est assez bien noté. */
    fun favoriteDishOf(personId: String): Flow<FavoriteDish?>

    suspend fun rename(personId: String, name: PersonName)

    /** Garde le carré [frame] de la photo [photoId], qui est ensuite effacée du téléphone. */
    suspend fun changePhoto(personId: String, photoId: String, frame: PhotoFrame)

    /** Mes initiales reviennent. */
    suspend fun removePhoto(personId: String)

    suspend fun switchTopic(topic: NotificationTopic, isEnabled: Boolean)

    /** Relit les réglages. Sans réseau, ceux du téléphone restent. */
    suspend fun refresh()
}
