package mg.beef.app.core.data.api

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.serialization.Serializable
import mg.beef.app.core.data.database.FavoriteEntity
import mg.beef.app.core.data.database.GoalEntity
import mg.beef.app.core.data.database.MenuItemEntity
import mg.beef.app.core.data.database.OutingAnswerEntity
import mg.beef.app.core.data.database.OutingEntity
import mg.beef.app.core.data.database.PlaceEntity

/** Une page de `GET /sync`. */
@Serializable
data class SyncPayload(
    val reset: Boolean,
    val hasMore: Boolean,
    val nextCursor: String,
    val crew: CrewPayload? = null,
    val places: List<PlacePayload>,
    val menuItems: List<MenuItemPayload>,
    val meals: List<MealPayload>,
    val outings: List<OutingPayload>,
    val goals: List<GoalPayload>,
    val favorites: List<FavoritesPayload> = emptyList(),
    val tastes: List<PersonTastesPayload> = emptyList(),
    val orders: List<OrderPayload> = emptyList(),
    val notifications: List<NotificationPayload> = emptyList(),
    val deletions: DeletionsPayload
)

@Serializable
data class DeletionsPayload(
    val photoIds: List<String>,
    val outingIds: List<String>,
    val mealIds: List<String>,
    val orderIds: List<String> = emptyList()
)

/** Lieux favoris d'une personne de la bande. */
@Serializable
data class FavoritesPayload(val userId: String, val placeIds: List<String>) {
    fun toRows() = placeIds.map { FavoriteEntity(userId, it) }
}

/** Sert à la réception et à l'ajout d'un lieu. Ce qui suit `aliases` vient de l'admin et ne s'envoie jamais. */
@Serializable
data class PlacePayload(
    val id: String,
    val name: String,
    val address: String? = null,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val aliases: List<String> = emptyList(),
    val phone: String? = null,
    val openingHours: String? = null,
    val isClosed: Boolean = false,
    val photoUrl: String? = null,
    val photoThumbnailUrl: String? = null,
    val photoCredit: String? = null,
    val isFromCommunity: Boolean = false,
    val isVerified: Boolean = false,
    val isHidden: Boolean = false,
    val isPending: Boolean = false,
    val isMine: Boolean = false
) {
    fun toRow() = PlaceEntity(
        id = id,
        name = name,
        address = address,
        type = type,
        aliases = aliases,
        latitude = latitude,
        longitude = longitude,
        phone = phone,
        openingHours = openingHours,
        isClosed = isClosed,
        photoUrl = photoUrl,
        photoThumbnailUrl = photoThumbnailUrl,
        photoCredit = photoCredit,
        isFromCommunity = isFromCommunity,
        isVerified = isVerified,
        isHidden = isHidden,
        isPending = isPending,
        isMine = isMine
    )
}

@Serializable
data class MenuItemPayload(
    val id: String,
    val placeId: String,
    val name: String,
    val category: String,
    val sizes: List<SizePayload>,
    val ingredients: String? = null,
    val section: String? = null,
    val position: Int,
    val tags: List<String> = emptyList(),
    val note: String? = null,
    val isCounted: Boolean,
    val isRetired: Boolean,
    val isFromCommunity: Boolean = false,
    val priceChangedAt: String? = null
) {
    fun toRow() = MenuItemEntity(
        id,
        placeId,
        name,
        category,
        sizes,
        ingredients,
        section,
        position,
        tags,
        note,
        isCounted,
        isRetired,
        isFromCommunity,
        priceChangedAt?.toEpochMillis()
    )
}

/** Sans nom pour une taille unique, sans prix s'il est inconnu. */
@Serializable
data class SizePayload(val label: String? = null, val price: Long? = null)

@Serializable
data class OutingPayload(
    val id: String,
    val authorId: String,
    val plannedAt: String,
    val placeId: String? = null,
    val mealId: String? = null,
    val answers: List<AnswerPayload>
) {
    fun toRow() = OutingEntity(id, authorId, plannedAt.toEpochMillis(), placeId, mealId)

    fun toAnswerRows() = answers.map { OutingAnswerEntity(id, it.userId, it.answer) }
}

@Serializable
data class AnswerPayload(val userId: String, val answer: String)

@Serializable
data class GoalPayload(
    val id: String,
    val type: String,
    val period: String? = null,
    val isWholeCrewRequired: Boolean,
    val placeId: String? = null,
    val count: Int,
    val total: Int,
    val isAchieved: Boolean,
    val periodEndsAt: String? = null
) {
    fun toRow() = GoalEntity(
        id,
        type,
        period,
        isWholeCrewRequired,
        placeId,
        count,
        total,
        isAchieved,
        periodEndsAt?.toEpochMillis()
    )
}

private val WireDate = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssxxx")

/** Format du contrat : décalage en `+03:00`, sans fraction de seconde. */
fun Long.toWireDate(): String = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(WireDate)

/** Dates du serveur en ISO 8601, avec leur décalage. */
fun String.toEpochMillis(): Long = OffsetDateTime.parse(this).toInstant().toEpochMilli()
