package mg.beef.app.feature.menu.data

import androidx.room.withTransaction
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.NewDishPayload
import mg.beef.app.core.data.api.NewDishesPayload
import mg.beef.app.core.data.api.SizePayload
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.database.MenuItemEntity
import mg.beef.app.core.data.database.MenuItemProgress
import mg.beef.app.core.data.database.OutboxEntity
import mg.beef.app.core.domain.EntryKind
import mg.beef.app.core.sync.SyncScheduler
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.menu.domain.DishCategory
import mg.beef.app.feature.menu.domain.DishSize
import mg.beef.app.feature.menu.domain.DishTag
import mg.beef.app.feature.menu.domain.MenuRepository

class RoomMenuRepository(private val database: BeefDatabase, private val scheduler: SyncScheduler) : MenuRepository {
    private val dao = database.menu()

    override suspend fun add(placeId: String, dish: Dish) {
        val body = BeefJson.encodeToString(NewDishesPayload(listOf(dish.toPayload())))
        database.withTransaction {
            dao.save(listOf(dish.toRow(placeId, dao.nextPosition(placeId)).copy(isFromCommunity = true)))
            queue(EntryKind.ADD_DISH, dish.id, body, placeId)
        }
        scheduler.request()
    }

    override suspend fun correct(placeId: String, before: Dish, after: Dish) {
        val changes = changesBetween(before, after)
        if (changes.isEmpty()) return
        database.withTransaction {
            val known = dao.dish(after.id) ?: return@withTransaction
            dao.save(listOf(after.toRow(placeId, known.position).copy(isFromCommunity = known.isFromCommunity)))
            queue(EntryKind.CORRECT_DISH, after.id, JsonObject(changes).toString(), placeId)
        }
        scheduler.request()
    }

    private suspend fun queue(kind: EntryKind, dishId: String, body: String, placeId: String) =
        database.outbox().add(OutboxEntity(database.crews().currentId(), kind, dishId, body, placeId))
}

/** Seulement ce qui a changé : une correction n'écrase pas celle d'un autre membre sur le même plat. */
private fun changesBetween(before: Dish, after: Dish): Map<String, JsonElement> = buildMap {
    if (before.name != after.name) put("name", JsonPrimitive(after.name))
    if (before.category != after.category) put("category", JsonPrimitive(after.category.code))
    if (before.sizes != after.sizes) put("sizes", BeefJson.encodeToJsonElement(after.sizes.map { it.toWireSize() }))
    // Un texte vidé s'envoie nul : le serveur efface alors le sien.
    if (before.ingredients != after.ingredients) put("ingredients", JsonPrimitive(after.ingredients.ifEmpty { null }))
    if (before.section != after.section) put("section", JsonPrimitive(after.section))
    if (before.tags != after.tags) put("tags", BeefJson.encodeToJsonElement(after.tags.map { it.code }))
    if (before.note != after.note) put("note", JsonPrimitive(after.note.ifEmpty { null }))
}

private fun DishSize.toPayload() = SizePayload(label, price)

/** Le contrat exige le prix, même inconnu. */
private fun DishSize.toWireSize() = JsonObject(mapOf("label" to JsonPrimitive(label), "price" to JsonPrimitive(price)))

private fun Dish.toPayload() = NewDishPayload(
    id = id,
    name = name,
    category = category.code,
    sizes = sizes.map { it.toWireSize() },
    ingredients = ingredients.ifEmpty { null },
    section = section,
    tags = tags.map { it.code },
    note = note.ifEmpty { null }
)

private fun Dish.toRow(placeId: String, position: Int) = MenuItemEntity(
    id = id,
    placeId = placeId,
    name = name,
    category = category.code,
    sizes = sizes.map { it.toPayload() },
    ingredients = ingredients.ifEmpty { null },
    section = section,
    position = position,
    tags = tags.map { it.code },
    note = note.ifEmpty { null },
    isCounted = isCounted,
    isRetired = false,
    priceChangedAt = priceChangedAt
)

/** Une catégorie ou une étiquette que cette version ne connaît pas ne cache pas le plat. */
fun MenuItemProgress.toDish() = Dish(
    id = item.id,
    name = item.name,
    category = DishCategory.entries.find { it.code == item.category } ?: DishCategory.OTHER,
    sizes = item.sizes.map { DishSize(it.label, it.price) },
    ingredients = item.ingredients.orEmpty(),
    section = item.section,
    tags = DishTag.entries.filter { it.code in item.tags }.toSet(),
    note = item.note.orEmpty(),
    isCounted = item.isCounted,
    isTasted = isTasted,
    rating = average,
    priceChangedAt = item.priceChangedAt,
    isRetired = item.isRetired
)
