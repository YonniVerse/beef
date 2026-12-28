package mg.beef.app.feature.outing.domain

import java.time.LocalDate
import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import mg.beef.app.feature.session.domain.Crew

/** Sortie prévue par la bande. Le repas enregistré la clôt : elle n'est alors plus ici. */
data class PlannedOuting(
    val id: String,
    val authorId: String,
    val plannedAt: LocalDateTime,
    val placeId: String?,
    val answers: Map<String, OutingAnswer> = emptyMap()
) {
    /** Le jour venu, on ne la modifie plus en premier : on enregistre le repas. */
    fun isDue(today: LocalDate): Boolean = plannedAt.toLocalDate() <= today

    /** Même règle que le serveur : sans son auteur dans la bande, une sortie appartient à tous. */
    fun canCancel(crew: Crew): Boolean = authorId == crew.selfId || crew.members.none { it.id == authorId }
}

enum class OutingAnswer(val code: String) {
    PRESENT("present"),
    MAYBE("maybe"),
    ABSENT("absent")
}

/** Repas passé, révélé ou non : ni note ni goût ici. */
data class CalendarMeal(
    val id: String,
    val placeId: String,
    val placeName: String,
    val eatenAt: LocalDateTime,
    val thumbnailUrl: String?
)

/** Sorties prévues et repas passés. Chaque action se voit tout de suite et part dès que possible. */
interface OutingRepository {
    /** De la plus proche à la plus lointaine. */
    fun plannedOutings(): Flow<List<PlannedOuting>>

    /** Du plus récent au plus ancien. */
    fun calendarMeals(): Flow<List<CalendarMeal>>

    suspend fun propose(plannedAt: Long, placeId: String?): String

    suspend fun change(id: String, plannedAt: Long, placeId: String?)

    suspend fun answer(id: String, answer: OutingAnswer)

    suspend fun cancel(id: String)
}
