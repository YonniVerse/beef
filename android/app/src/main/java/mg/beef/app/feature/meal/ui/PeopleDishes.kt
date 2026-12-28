package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealDish
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.canFill
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

/** Les plats de chacun, les miens d'abord. Rien ici ne parle des notes. */
@Composable
fun PeopleDishes(meal: Meal, crew: Crew, onFill: (personId: String) -> Unit, onTakeToo: (MealDish) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Text(stringResource(R.string.meal_dishes_title), style = BeefText.cardTitle)
        meal.people.sortedByDescending { it.id == meal.selfId }.forEach { person ->
            PersonDishes(meal, person, crew, onFill, onTakeToo)
        }
    }
}

@Composable
private fun PersonDishes(
    meal: Meal,
    person: MealPerson,
    crew: Crew,
    onFill: (personId: String) -> Unit,
    onTakeToo: (MealDish) -> Unit
) {
    val isSelf = person.id == meal.selfId
    val myDishIds = meal.myDishes.map { it.id }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            // Le nom est écrit à côté : TalkBack ne le lit qu'une fois.
            MemberFaces(listOf(CrewMember(person.id, person.name)), crew, Modifier.clearAndSetSemantics { })
            Column {
                val name = if (isSelf) stringResource(R.string.member_self, person.name) else person.name
                Text(name, style = BeefText.action)
                meal.originOf(person)?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
            }
        }
        person.dishes.forEach { dish ->
            // Après la révélation, ma part ne s'envoie qu'une fois : elle se choisit en entier.
            val canTake = !isSelf && !meal.isRevealed && dish.id !in myDishIds && meal.canFill(meal.selfId)
            DishLine(dish, onTakeToo = { onTakeToo(dish) }.takeIf { canTake })
        }
        // Tant que je n'ai rien choisi, l'action principale de la page le propose déjà.
        if (meal.canFill(person.id) && !(isSelf && person.dishes.isEmpty())) {
            val text = when {
                isSelf -> stringResource(R.string.share_edit)
                person.dishes.isEmpty() -> stringResource(R.string.share_fill_for, person.name)
                else -> stringResource(R.string.share_edit_for, person.name)
            }
            BeefButton(text, { onFill(person.id) }, style = ButtonStyle.QUIET)
        }
    }
}

/** Qui a choisi ces plats, si ce n'est pas la personne elle-même. */
@Composable
private fun Meal.originOf(person: MealPerson): String? {
    val filler = people.find { it.id == person.filledById }?.name
    return when {
        person.dishes.isEmpty() -> stringResource(R.string.share_empty)
        person.filledById == person.id || person.filledById == null -> null
        person.filledById == selfId -> stringResource(R.string.share_filled_by_me)
        filler == null -> stringResource(R.string.share_filled_by_someone)
        else -> stringResource(R.string.share_filled_by, filler)
    }
}

@Composable
private fun DishLine(dish: MealDish, onTakeToo: (() -> Unit)?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().heightIn(min = if (onTakeToo == null) 0.dp else 56.dp)
    ) {
        Text(dish.title(), Modifier.weight(1f))
        if (onTakeToo != null) {
            val spoken = stringResource(R.string.share_take_too_spoken, dish.name)
            // Un bouton de page prend toute la largeur et écraserait le nom du plat.
            ChoiceChip(
                label = stringResource(R.string.share_take_too),
                isSelected = false,
                modifier = Modifier
                    .clickable(role = Role.Button, onClick = onTakeToo)
                    .semantics { contentDescription = spoken }
            )
        }
    }
}

@Composable
fun MealDish.title(): String = listOfNotNull(name, sizeLabel, price?.let { ariary(it) }).joinToString()
