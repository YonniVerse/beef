package mg.beef.app.feature.taste.domain

import java.time.ZoneId
import mg.beef.app.feature.album.domain.MealPhotos

/**
 * Une photo du groupe par famille, la plus récente. Une photo ne dit pas quel plat elle montre : un repas ne compte que
 * si tous ses plats contiennent la famille, et si l'on sait ce que chacun a mangé.
 */
fun findFamilyPhotos(eaten: List<EatenDish>, meals: List<MealPhotos>, zone: ZoneId): Map<TasteFamily, String> {
    val tables = eaten.groupBy { it.placeId to it.eatenAt }
    return buildMap {
        meals.sortedByDescending { it.eatenAt }.forEach { meal ->
            val photo = meal.photos.firstOrNull()?.thumbnail ?: return@forEach
            val table = tables[meal.placeId to meal.eatenAt.atZone(zone).toInstant().toEpochMilli()].orEmpty()
            if (!table.map { it.personId }.containsAll(meal.guestIds)) return@forEach
            table.findSharedFamilies().forEach { putIfAbsent(it, photo) }
        }
    }
}

/** Les familles présentes dans chaque plat. Une boisson à côté de l'assiette ne compte pas. */
private fun List<EatenDish>.findSharedFamilies(): Set<TasteFamily> = map { it.dish }.filter { it.isCounted }.distinct()
    .map { it.readMakeup().families }
    .reduceOrNull { shared, families -> shared intersect families }.orEmpty()
