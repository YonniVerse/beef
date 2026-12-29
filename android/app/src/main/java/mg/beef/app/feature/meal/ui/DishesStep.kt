package mg.beef.app.feature.meal.ui

import androidx.compose.runtime.Composable
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.session.domain.Crew

/** Mes plats, et avec qui je les ai partagés. Les autres rempliront le reste de leur côté. */
@Composable
fun DishesStep(
    draft: MealDraft,
    menu: List<Dish>,
    crew: Crew,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onAddDish: () -> Unit
) = DishPicker(
    menu = menu,
    chosen = draft.shareOf(draft.authorId),
    table = DishTable(draft.authorId, crew.members.filter { it.id in draft.participantIds }, crew),
    onChange = { dishes -> onChange { it.withShare(it.authorId, dishes) } },
    onAddDish = onAddDish
)
