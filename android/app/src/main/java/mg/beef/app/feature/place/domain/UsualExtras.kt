package mg.beef.app.feature.place.domain

/** Médiane des repas où l'information a été donnée, avec leur nombre. */
data class Usual(val median: Long, val mealCount: Int)

/** Attente en minutes et frais en ariary d'un repas à emporter ou livré. */
data class MealExtrasRecord(val waitMinutes: Int?, val packagingFee: Long?, val deliveryFee: Long?)

/** Ce qu'un lieu demande d'habitude. Une ligne absente n'a jamais été renseignée. */
data class UsualExtras(val wait: Usual? = null, val packaging: Usual? = null, val delivery: Usual? = null) {
    val isEmpty: Boolean get() = wait == null && packaging == null && delivery == null
}

fun List<MealExtrasRecord>.toUsual() = UsualExtras(
    wait = mapNotNull { it.waitMinutes?.toLong() }.toUsual(),
    packaging = mapNotNull { it.packagingFee }.toUsual(),
    delivery = mapNotNull { it.deliveryFee }.toUsual()
)

@JvmName("medianOf")
private fun List<Long>.toUsual(): Usual? {
    if (isEmpty()) return null
    val sorted = sorted()
    val middle = size / 2
    // Un nombre pair de repas n'a pas de milieu : la moyenne des deux du centre, arrondie.
    val median = if (size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle] + 1) / 2
    return Usual(median, size)
}
