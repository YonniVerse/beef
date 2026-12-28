package mg.beef.app.feature.outing.domain

import java.time.LocalDateTime
import kotlinx.coroutines.flow.Flow
import mg.beef.app.feature.outing.domain.OutingRepository
import mg.beef.app.feature.session.domain.CrewMember

/** Un repas de la bande, tel qu'on s'en souvient : où, quand, avec qui. */
data class Outing(
    val id: String,
    val title: String,
    val date: LocalDateTime,
    val placeId: String,
    val members: List<CrewMember>,
    val photo: String? = null,
    /** Faux tant que le repas n'existe que sur ce téléphone. */
    val isSent: Boolean = true
)

/** Sorties de la bande, de la plus récente à la plus ancienne. */
fun interface OutingRepository {
    fun outings(): Flow<List<Outing>>
}
