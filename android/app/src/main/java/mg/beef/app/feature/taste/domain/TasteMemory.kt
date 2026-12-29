package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish

/**
 * Plat mangé par une personne. [taste], de 1 à 5, manque si elle n'a pas noté ou si sa note est encore secrète.
 * Seule ma propre note peut être donnée avant la révélation, avec [isRevealed] à faux : elle ne sert alors qu'à moi.
 */
data class EatenDish(
    val personId: String,
    val dish: Dish,
    val placeId: String,
    /** En millisecondes depuis 1970. */
    val eatenAt: Long,
    val taste: Int? = null,
    val isRevealed: Boolean = true
)

/** « Pas ce soir » : caché jusqu'à [hiddenUntil], puis un peu moins proposé pendant un temps. En millisecondes. */
data class SkippedPlace(val placeId: String, val skippedAt: Long, val hiddenUntil: Long)

/** Tout ce que le moteur sait des goûts : les réponses déclarées, par personne, et les repas du groupe. */
data class TasteMemory(
    val answers: Map<String, Map<TasteFamily, TasteAnswer>> = emptyMap(),
    val eaten: List<EatenDish> = emptyList(),
    val skips: List<SkippedPlace> = emptyList()
)
