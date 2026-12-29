package mg.beef.app.feature.menu.domain

import mg.beef.app.core.domain.toSearchText

/** Mêmes valeurs que le serveur. */
enum class DishCategory(val code: String) {
    STARTER("starter"),
    PIZZA("pizza"),
    MAIN("main"),
    DESSERT("dessert"),
    DRINK("drink"),
    OTHER("other")
}

enum class DishTag(val code: String) { NO_PORK("no_pork"), VEGETARIAN("vegetarian") }

/** [label] manque pour une taille unique, [price] s'il est inconnu. En ariary. */
data class DishSize(val label: String? = null, val price: Long? = null)

/**
 * Plat de la carte et ce que la bande en a fait. [isCounted] : il fait avancer la carte, décidé par le serveur.
 * [rating] reste vide tant que les notes du repas ne sont pas révélées.
 */
data class Dish(
    val id: String,
    val name: String,
    val category: DishCategory = DishCategory.MAIN,
    val sizes: List<DishSize> = listOf(DishSize()),
    val ingredients: String = "",
    val section: String? = null,
    val tags: Set<DishTag> = emptySet(),
    val note: String = "",
    val isCounted: Boolean = true,
    val isTasted: Boolean = false,
    val rating: Double? = null,
    /** Dernier changement de prix par quelqu'un. Vide pour une carte importée et jamais corrigée. */
    val priceChangedAt: Long? = null,
    /** Retiré de la carte : il garde ses notes, mais ne se choisit plus. */
    val isRetired: Boolean = false
) {
    // Préparé une fois avec la carte, et non à chaque lettre tapée dans la recherche.
    private val searchText = "$name $ingredients ${section.orEmpty()}".toSearchText()

    val hasSizes: Boolean get() = sizes.size > 1

    /** [query] est déjà passé par [toSearchText]. Chaque mot doit s'y trouver. */
    fun matches(query: String): Boolean = query.split(' ').all { it in searchText }
}

/** Les plats à proposer. Un plat retiré reste pour qui l'a déjà choisi, sinon son repas ne se corrigerait plus. */
fun List<Dish>.toChooseFrom(chosenIds: Set<String>): List<Dish> = filter { !it.isRetired || it.id in chosenIds }
