package mg.beef.app.feature.taste.domain

import kotlin.math.pow

private const val MILLIS_PER_DAY = 86_400_000.0

/** Le temps passé, jamais négatif : l'heure d'un téléphone peut être en retard. */
internal fun daysBetween(from: Long, now: Long): Double = ((now - from) / MILLIS_PER_DAY).coerceAtLeast(0.0)

/** Ramène une note de 1 à 5 entre -1 et 1. */
internal fun Double.toLiking(): Double = (this - TasteSettings.MIDDLE_NOTE) / TasteSettings.NOTE_SPAN

/** Une note, prête à être comptée. */
internal class NotedDish(val eaten: EatenDish, val families: Set<TasteFamily>, val note: Int, val weight: Double)

/** Goûts d'une personne : ce qu'elle a déclaré, et ce que ses notes laissent deviner. */
internal class PersonTaste(val id: String, private val answers: Map<TasteFamily, TasteAnswer>, eaten: List<NotedDish>) {
    private val habits = eaten.findHabits()
    private val ownNotes = eaten.groupBy { it.eaten.dish.id }.mapValues { (_, notes) -> notes.averageNote() }

    val neverFamilies: Set<TasteFamily> = answers.filterValues { it == TasteAnswer.NEVER }.keys
    val isLittleKnown: Boolean = answers.isEmpty() && eaten.size < TasteSettings.KNOWN_NOTES

    /** Ce que l'on peut dire à l'écran : déclaré, ou net dans les notes déjà révélées. */
    val lovedFamilies: Set<TasteFamily> =
        answers.filterValues { it == TasteAnswer.LOVE }.keys + eaten.findShownLoves().filter { it !in answers }

    fun ownLikingOf(dishId: String): Double? = ownNotes[dishId]?.toLiking()

    fun likingOf(families: Set<TasteFamily>): Double = families.sumOf { likingOf(it) }.coerceIn(-1.0, 1.0)

    /** Déclaré avant deviné. */
    private fun likingOf(family: TasteFamily): Double = when (answers[family]) {
        TasteAnswer.LOVE -> TasteSettings.LOVE
        TasteAnswer.MEH -> TasteSettings.MEH
        TasteAnswer.NEVER -> -1.0
        null -> habits[family] ?: 0.0
    }
}

private fun List<NotedDish>.averageNote(): Double = sumOf { it.note * it.weight } / sumOf { it.weight }

/** Chaque famille est comparée à la moyenne de la personne : quelqu'un qui met 5 partout n'aime pas tout également. */
private fun List<NotedDish>.findHabits(): Map<TasteFamily, Double> {
    if (isEmpty()) return emptyMap()
    val usual = averageNote()
    return TasteFamily.entries.associateWith { family ->
        val notes = filter { family in it.families }
        val gap = notes.sumOf { (it.note - usual) * it.weight } / TasteSettings.NOTE_SPAN
        (gap / (notes.sumOf { it.weight } + TasteSettings.HABIT_DOUBT))
            .coerceIn(-TasteSettings.HABIT_LIMIT, TasteSettings.HABIT_LIMIT)
    }
}

private fun List<NotedDish>.findShownLoves(): Set<TasteFamily> {
    val revealed = filter { it.eaten.isRevealed }
    return revealed.findHabits().filter { (family, liking) ->
        liking >= TasteSettings.SHOWN_HABIT &&
            revealed.count { family in it.families } >= TasteSettings.SHOWN_HABIT_NOTES
    }.keys
}

/** Note d'un plat dont l'âge réduit le poids. */
internal fun EatenDish.toNoted(families: Set<TasteFamily>, now: Long): NotedDish? = taste?.let { note ->
    NotedDish(this, families, note, weight = 0.5.pow(daysBetween(eatenAt, now) / TasteSettings.HALF_LIFE_DAYS))
}
