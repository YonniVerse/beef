package mg.beef.app.feature.meal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.getOrNull
import kotlin.math.min
import kotlinx.serialization.json.Json
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.PageStep
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.RatingDraft

private val DraftSaver = Saver<RatingDraft, String>(
    save = { Json.encodeToString(it) },
    restore = { Json.decodeFromString<RatingDraft>(it) }
)

/** [start] est la note déjà commencée ou enregistrée, et [onKeep] reçoit chaque changement. */
class RatingEntry(val start: RatingDraft, val onKeep: (RatingDraft) -> Unit, val onSave: (RatingDraft) -> Unit)

/** Ma note : un plat à la fois, puis le reste du repas. S'ouvre sur le premier plat qui n'a pas encore sa note. */
@Composable
fun RatingScreen(meal: Meal, entry: RatingEntry, onClose: () -> Unit) {
    var draft by rememberSaveable(stateSaver = DraftSaver) { mutableStateOf(entry.start) }
    val dishes = meal.myDishes
    var step by rememberSaveable { mutableIntStateOf(entry.start.firstStep(dishes)) }
    // Un plat a pu partir pendant la note.
    val dish = dishes.getOrNull(step)
    var isRefused by rememberSaveable(step) { mutableStateOf(false) }
    val change = { changed: RatingDraft ->
        draft = changed
        isRefused = false
        entry.onKeep(changed)
    }
    val goBack = { if (step == 0) onClose() else step = min(step, dishes.size) - 1 }
    BackHandler(enabled = step > 0, onBack = goBack)
    if (dish == null) {
        val pageStep = PageStep(dishes.size + 1, dishes.size + 1)
        return MealRatingPage(meal, draft, pageStep, change, { entry.onSave(draft) }, goBack)
    }
    PageFrame(
        title = null,
        onClose = goBack,
        step = PageStep(step + 1, dishes.size + 1),
        action = {
            if (isRefused) ErrorMessage(stringResource(R.string.error_rating_dish))
            val next = dishes.getOrNull(step + 1)?.let { stringResource(R.string.rating_next_dish, it.name) }
            BeefButton(next ?: stringResource(R.string.rating_next_meal), {
                if (dish.id in draft.tastes) step += 1 else isRefused = true
            })
        }
    ) {
        DishRating(meal, dish, draft.tastes[dish.id]) { score ->
            change(draft.copy(tastes = draft.tastes + (dish.id to score)))
        }
    }
}

/** Tout est déjà noté : on relit depuis le début. */
private fun RatingDraft.firstStep(dishes: List<MealDish>): Int {
    val isStarted = tastes.isNotEmpty()
    val missing = dishes.indexOfFirst { it.id !in tastes }
    return if (isStarted && missing > 0) missing else 0
}
