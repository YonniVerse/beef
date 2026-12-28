package mg.beef.app.core.data.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Les dates sont en millisecondes depuis 1970, et les énumérations gardent le texte du serveur.
 * L'attente et les frais, en ariary, n'existent que hors place.
 */
@Entity(tableName = "meals", indices = [Index("placeId")])
data class MealEntity(
    @PrimaryKey val id: String,
    val placeId: String,
    val eatenAt: Long,
    val mode: String,
    val proofType: String,
    val waitMinutes: Int?,
    val packagingFee: Long?,
    val deliveryFee: Long?,
    /** Où on a mangé, hors place seulement. */
    val eatenAtPlaceId: String?,
    val isRevealed: Boolean,
    /** Fixé par le serveur : vide tant que le repas n'est pas envoyé. */
    val revealsAt: Long?
)

/** Le nom est gardé ici : une personne présente a pu quitter la bande depuis. */
@Entity(
    tableName = "meal_participants",
    primaryKeys = ["mealId", "userId"],
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)]
)
data class MealParticipantEntity(
    val mealId: String,
    val userId: String,
    val name: String,
    val avatarUrl: String?,
    val hasRated: Boolean
)

@Entity(
    tableName = "meal_dishes",
    primaryKeys = ["mealId", "menuItemId"],
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)]
)
data class MealDishEntity(val mealId: String, val menuItemId: String, val sizeLabel: String?, val price: Long?)

/** [taste] reste vide tant que le serveur ne montre pas la note de cette personne. */
@Entity(
    tableName = "meal_dish_eaters",
    primaryKeys = ["mealId", "menuItemId", "userId"],
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)],
    indices = [Index("menuItemId")]
)
data class MealDishEaterEntity(val mealId: String, val menuItemId: String, val userId: String, val taste: Int?)

@Entity(
    tableName = "ratings",
    primaryKeys = ["mealId", "userId"],
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)]
)
data class RatingEntity(
    val mealId: String,
    val userId: String,
    val quantity: Int?,
    val price: Int?,
    val ambiance: Int?,
    val welcome: Int?,
    val service: Int?,
    val comment: String?
)

/** [url], l'original, expire au bout d'une heure. [thumbnailUrl] n'expire pas. */
@Entity(
    tableName = "photos",
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)],
    indices = [Index("mealId")]
)
data class PhotoEntity(
    @PrimaryKey val id: String,
    val mealId: String,
    val authorId: String,
    val thumbnailUrl: String,
    val url: String
)

/** Un repas et tout ce qui voyage avec lui. */
class MealRows(
    val meal: MealEntity,
    val participants: List<MealParticipantEntity>,
    val dishes: List<MealDishEntity>,
    val eaters: List<MealDishEaterEntity>,
    val ratings: List<RatingEntity>,
    val photos: List<PhotoEntity>
)

class MealMemory(
    @Embedded val meal: MealEntity,
    val placeName: String,
    @Relation(parentColumn = "id", entityColumn = "mealId") val participants: List<MealParticipantEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val photos: List<PhotoEntity>
)

/** Tout ce que montre la page d'un repas, sauf le nom de ses plats. */
data class MealDetails(
    @Embedded val meal: MealEntity,
    val placeName: String,
    val spotName: String?,
    @Relation(parentColumn = "id", entityColumn = "mealId") val participants: List<MealParticipantEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val eaters: List<MealDishEaterEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val ratings: List<RatingEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val photos: List<PhotoEntity>
)

data class NamedMealDish(@Embedded val dish: MealDishEntity, val name: String)

/** Repas en cours de saisie, un seul par bande. [body] est le brouillon en JSON. */
@Entity(tableName = "meal_drafts")
data class MealDraftEntity(@PrimaryKey val crewId: String, val body: String)

/** Repas dont la révélation a déjà été jouée sur ce téléphone. */
@Entity(tableName = "seen_reveals")
data class SeenRevealEntity(@PrimaryKey val mealId: String)
