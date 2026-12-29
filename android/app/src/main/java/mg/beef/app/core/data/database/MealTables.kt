package mg.beef.app.core.data.database

import androidx.room.ColumnInfo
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
    /** Qui a ouvert le repas. */
    val authorId: String,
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
    val hasRated: Boolean,
    /** Qui a saisi ses plats : personne si nul, elle-même si sa part est confirmée. */
    val filledById: String?
)

/**
 * Plat d'une personne, dans sa taille et à son prix. [taste] reste vide tant que le serveur ne montre pas la note
 * de cette personne.
 */
@Entity(
    tableName = "meal_dish_eaters",
    primaryKeys = ["mealId", "menuItemId", "userId"],
    foreignKeys = [ForeignKey(MealEntity::class, ["id"], ["mealId"], onDelete = CASCADE)],
    indices = [Index("menuItemId")]
)
data class MealDishEaterEntity(
    val mealId: String,
    val menuItemId: String,
    val userId: String,
    val sizeLabel: String?,
    val price: Long?,
    val taste: Int?,
    /** Les autres personnes de la même assiette. */
    @ColumnInfo(defaultValue = "[]") val sharedWith: List<String> = emptyList()
)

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

/** Un repas tel que le serveur l'a donné, sauf le nom de ses plats. */
data class MealDetails(
    @Embedded val meal: MealEntity,
    val placeName: String,
    @Relation(parentColumn = "id", entityColumn = "mealId") val participants: List<MealParticipantEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val eaters: List<MealDishEaterEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val ratings: List<RatingEntity>,
    @Relation(parentColumn = "id", entityColumn = "mealId") val photos: List<PhotoEntity>
)

data class DishName(val id: String, val name: String)

/** Repas en cours de saisie : un par commande, et un sans commande, où [orderId] est vide. [body] est en JSON. */
@Entity(tableName = "meal_drafts", primaryKeys = ["crewId", "orderId"])
data class MealDraftEntity(
    val crewId: String,
    val body: String,
    @ColumnInfo(defaultValue = "") val orderId: String = ""
)

/** Repas dont la révélation a déjà été jouée sur ce téléphone. */
@Entity(tableName = "seen_reveals")
data class SeenRevealEntity(@PrimaryKey val mealId: String)

/** Repas ouvert ici, que le serveur a réuni à [mealId]. Une page déjà ouverte garde l'ancien identifiant. */
@Entity(tableName = "meal_aliases")
data class MealAliasEntity(@PrimaryKey val id: String, val mealId: String)
