package mg.beef.app.feature.meal.domain

/** Ce qu'un repas a ajouté : [newCount] plats jamais goûtés avant lui, parmi les [tastedCount] goûtés à ce jour. */
data class MealGain(val newCount: Int, val tastedCount: Int, val countedCount: Int) {
    val share: Float get() = tastedCount.toFloat() / countedCount
    val newShare: Float get() = newCount.toFloat() / countedCount

    companion object {
        /** Nul si le téléphone n'en sait pas assez : lieu sans carte, aucun plat choisi, ou plat inconnu ici. */
        fun of(menu: List<DishPast>, eatenIds: Set<String>): MealGain? {
            val counted = menu.filter { it.isCounted }
            val isKnown = eatenIds.isNotEmpty() && menu.map { it.id }.containsAll(eatenIds)
            if (!isKnown || counted.isEmpty()) return null
            return MealGain(
                newCount = counted.count { it.id in eatenIds && !it.wasTastedBefore },
                tastedCount = counted.count { it.isTasted },
                countedCount = counted.size
            )
        }
    }
}

/** Un plat de la carte et ce que la bande en avait fait avant un repas donné. */
data class DishPast(val id: String, val isCounted: Boolean, val isTasted: Boolean, val wasTastedBefore: Boolean)
