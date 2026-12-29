package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.EmptyPlate
import mg.beef.app.core.ui.PhotoPlate
import mg.beef.app.feature.album.domain.MealPhotos
import mg.beef.app.feature.goal.domain.GoalPeriod
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.goal.domain.GoalProgress
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone

/** Au-delà, les assiettes seraient trop petites : une barre prend leur place. */
const val MAX_PLATES = 4
val PlateSize = 88.dp

/** Les repas qui ont rempli cet objectif pendant sa période, du premier au dernier. */
fun GoalPlan.Outings.countedMeals(meals: List<MealPhotos>, crewIds: Set<String>, today: LocalDate): List<MealPhotos> =
    meals.filter { meal ->
        val day = meal.eatenAt.toLocalDate()
        val isInPeriod = day.year == today.year && (period == GoalPeriod.YEAR || day.month == today.month)
        isInPeriod && (!isWholeCrewRequired || meal.guestIds.containsAll(crewIds))
    }.sortedBy { it.eatenAt }

/** Une assiette par sortie voulue, remplie par la photo du repas. Le compte est écrit à côté : TalkBack les ignore. */
@Composable
fun GoalPlates(progress: GoalProgress, meals: List<MealPhotos>, places: List<Place>, modifier: Modifier = Modifier) {
    Row(modifier, Arrangement.spacedBy(12.dp)) {
        repeat(progress.total) { index ->
            val plate = Modifier.weight(1f, fill = false).widthIn(max = PlateSize).aspectRatio(1f)
            if (index < progress.count) FullPlate(meals.getOrNull(index), places, plate) else EmptyPlate(plate)
        }
    }
}

@Composable
private fun FullPlate(meal: MealPhotos?, places: List<Place>, modifier: Modifier) {
    val place = places.find { it.id == meal?.placeId }
    PhotoPlate(
        photo = meal?.photos?.firstOrNull()?.thumbnail ?: place?.photo,
        name = meal?.placeName.orEmpty(),
        tone = place?.tone ?: ColorPair.PROGRESS.background,
        modifier = modifier
    )
}
