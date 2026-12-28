package mg.beef.app.feature.order.domain

import kotlinx.coroutines.flow.Flow
import mg.beef.app.feature.meal.domain.MealMode

/** Commandes communes à la bande. Chaque changement se voit tout de suite et part dès que possible. */
interface OrderRepository {
    /** Celles qu'aucun repas n'a reprises, de la plus ancienne à la plus récente. */
    val orders: Flow<List<Order>>

    suspend fun find(id: String): Order?

    /** Rend l'identifiant de la commande, ou de celle qui court déjà au même lieu et dans le même mode. */
    suspend fun start(placeId: String, mode: MealMode, startedAt: Long): String

    /** [stoppedAt] nul : personne ne sait combien de temps on a attendu. Sans effet si elle est déjà arrêtée. */
    suspend fun stop(id: String, stoppedAt: Long?)

    /** Une heure nulle ne change pas. Donner [stoppedAt] arrête aussi la commande. */
    suspend fun correct(id: String, startedAt: Long?, stoppedAt: Long?)

    suspend fun abandon(id: String)
}
