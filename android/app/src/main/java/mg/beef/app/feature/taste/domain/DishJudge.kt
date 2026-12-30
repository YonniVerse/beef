package mg.beef.app.feature.taste.domain

import mg.beef.app.feature.menu.domain.Dish

/** Un plat et ce que la carte en dit, lu une seule fois pour tout le groupe. */
internal class ReadDish(val dish: Dish) {
    val makeup: DishMakeup = dish.readMakeup()
}

/** Un plat retiré de la carte garde ses notes, mais ne se propose plus. */
internal val Dish.isOffered: Boolean get() = isCounted && !isRetired

/** Envie d'une personne pour un plat. [doubts] : ce qu'elle ne mange jamais et qu'il contient peut-être. */
internal class DishAppeal(val liking: Double, val isNew: Boolean, val doubts: List<TasteFamily> = emptyList()) {
    val hasDoubt: Boolean get() = doubts.isNotEmpty()
}

/** Croise les goûts de chacun, les notes révélées du groupe et ce qui a déjà été mangé. */
internal class DishJudge(private val memory: TasteMemory, now: Long) {
    private val notes = readNotes(memory.eaten, now)
    private val tasted = memory.eaten.mapTo(mutableSetOf()) { it.personId to it.dish.id }

    // Une note encore secrète ne sort pas du calcul de son auteur.
    private val crewLikings = notes.filter { it.eaten.isRevealed }.groupBy { it.eaten.dish.id }
        .mapValues { (_, dishNotes) -> dishNotes.sharedLiking() }

    fun knowPerson(id: String) = PersonTaste(id, memory.answers[id].orEmpty(), notes.filter { it.eaten.personId == id })

    /** Rend `null` si le plat contient ce que la personne ne mange jamais. */
    fun judge(read: ReadDish, person: PersonTaste): DishAppeal? {
        val families = read.makeup.families
        if (families.any { it in person.neverFamilies }) return null
        val isNew = (person.id to read.dish.id) !in tasted
        val doubts = person.neverFamilies.filter { read.makeup.mayHide(it) }
        val ownLiking = person.ownLikingOf(read.dish.id)?.let { it * TasteSettings.OWN_NOTE_WEIGHT }
        val guessed = person.likingOf(families) + (crewLikings[read.dish.id] ?: 0.0)
        val liking = (ownLiking ?: guessed) +
            (if (isNew) TasteSettings.NEW_DISH_BONUS else 0.0) -
            (if (doubts.isNotEmpty()) TasteSettings.DOUBT_COST else 0.0)
        return DishAppeal(liking, isNew, doubts)
    }
}

private fun readNotes(eaten: List<EatenDish>, now: Long): List<NotedDish> {
    val makeups = eaten.filter { it.taste != null }.distinctBy { it.dish.id }
        .associate { it.dish.id to it.dish.readMakeup() }
    return eaten.mapNotNull { it.toNoted(makeups[it.dish.id]?.families.orEmpty(), now) }
}

private fun List<NotedDish>.sharedLiking(): Double = TasteSettings.CREW_WEIGHT *
    sumOf { it.note.toDouble().toLiking() } / (size + TasteSettings.CREW_DOUBT)

/** Avis du groupe : la moyenne, tirée vers la personne la moins contente pour ne sacrifier personne. */
internal fun List<Double>.toGroupLiking(): Double = blendLiking(average(), min())

internal fun blendLiking(average: Double, lowest: Double): Double =
    average * (1 - TasteSettings.LEAST_HAPPY_WEIGHT) + lowest * TasteSettings.LEAST_HAPPY_WEIGHT
