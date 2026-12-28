package mg.beef.app.feature.menu.domain

/** Corrections de la carte d'un lieu. Elles s'affichent tout de suite et partent dès que possible. */
interface MenuRepository {
    suspend fun add(placeId: String, dish: Dish)

    suspend fun correct(placeId: String, before: Dish, after: Dish)
}
