package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LinkRow
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SectionAction
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.MealPerson
import mg.beef.app.feature.meal.domain.Plate
import mg.beef.app.feature.meal.domain.canFill
import mg.beef.app.feature.meal.domain.plates
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.CrewMember
import mg.beef.app.feature.session.ui.MemberFaces

private val CardShape = RoundedCornerShape(24.dp)

/** Ce qui se fait depuis la table. [onFill] ouvre les plats d'une personne. */
class TableActions(val onFill: (personId: String) -> Unit, val onJoin: (Plate) -> Unit)

/** Les assiettes du repas, une carte chacune, puis ceux qui n'ont encore rien choisi. Rien ici ne parle des notes. */
@Composable
fun TableDishes(meal: Meal, crew: Crew, actions: TableActions) {
    val add = SectionAction(R.string.table_add) { actions.onFill(meal.selfId) }.takeIf { meal.canFill(meal.selfId) }
    Section(stringResource(R.string.table_title), topPadding = 0.dp, action = add) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            meal.plates().forEach { PlateCard(meal, it, crew, actions) }
            meal.people.filter { it.dishes.isEmpty() && it.id != meal.selfId }.forEach { person ->
                MissingShare(person, onFill = { actions.onFill(person.id) }.takeIf { meal.canFill(person.id) })
            }
        }
    }
}

/** Toucher la carte change la part de qui en mange : la mienne d'abord, sinon celle que je peux encore remplir. */
@Composable
private fun PlateCard(meal: Meal, plate: Plate, crew: Crew, actions: TableActions) {
    val editable = plate.eaters.find { meal.canFill(it.id) }
    val label = editable?.let {
        if (it.id ==
            meal.selfId
        ) {
            stringResource(R.string.share_edit)
        } else {
            stringResource(R.string.share_edit_for, it.name)
        }
    }
    val touch = editable?.let { person ->
        Modifier.clickable(onClickLabel = label, role = Role.Button) { actions.onFill(person.id) }
    }
    val canJoin = !meal.isRevealed && meal.canFill(meal.selfId) && meal.myDishes.none { it.id == plate.dish.id }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(ColorPair.FIELD.background)
            .then(touch ?: Modifier)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        PlateLine(meal, plate, crew)
        if (canJoin) JoinPlate(plate, onJoin = { actions.onJoin(plate) })
    }
}

@Composable
private fun PlateLine(meal: Meal, plate: Plate, crew: Crew) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics(mergeDescendants = true) { }
    ) {
        Column(Modifier.weight(1f)) {
            Text(plate.dish.name, color = ColorPair.FIELD.foreground, style = BeefText.cardTitle)
            Text(plate.facts(meal), color = ColorPair.SECONDARY_FIELD.foreground)
            meal.originOf(plate)?.let { Text(it, color = ColorPair.SECONDARY_FIELD.foreground) }
        }
        // Seul, son nom est déjà écrit : TalkBack ne le lit qu'une fois.
        val faces = if (plate.eaters.size == 1) Modifier.clearAndSetSemantics { } else Modifier
        val eaters = plate.eaters.map { CrewMember(it.id, it.name) }
        MemberFaces(eaters, crew, faces, ring = ColorPair.FIELD.background, size = 42.dp)
    }
}

@Composable
private fun JoinPlate(plate: Plate, onJoin: () -> Unit) {
    val spoken = stringResource(R.string.plate_join_spoken, plate.dish.name)
    ChoiceChip(
        label = stringResource(R.string.plate_join),
        isSelected = false,
        modifier = Modifier.clickable(role = Role.Button, onClick = onJoin).semantics { contentDescription = spoken },
        rest = ColorPair.BODY
    )
}

/** « À deux, 30 000 Ar » ou « Pour Toky, L, 12 000 Ar ». */
@Composable
private fun Plate.facts(meal: Meal): String {
    val single = eaters.singleOrNull()
    val who = when {
        single == null -> eatersText(eaters.size)
        single.id == meal.selfId -> stringResource(R.string.plate_for_me)
        else -> stringResource(R.string.plate_for, single.name)
    }
    return listOfNotNull(who, dish.sizeLabel, dish.price?.let { ariary(it) }).joinToString()
}

@Composable
fun eatersText(count: Int): String {
    val numbers = stringArrayResource(R.array.eater_counts)
    return stringResource(R.string.plate_shared, numbers.getOrNull(count - 2) ?: count.toString())
}

/** Qui a choisi cette assiette, tant qu'aucun de ceux qui en mangent ne l'a confirmée. */
@Composable
private fun Meal.originOf(plate: Plate): String? {
    val fillerId = plate.eaters.first().filledById
    val filler = people.find { it.id == fillerId }?.name
    return when {
        fillerId == null || plate.eaters.any { it.filledById == it.id } -> null
        fillerId == selfId -> stringResource(R.string.share_filled_by_me)
        filler == null -> stringResource(R.string.share_filled_by_someone)
        else -> stringResource(R.string.share_filled_by, filler)
    }
}

@Composable
private fun MissingShare(person: MealPerson, onFill: (() -> Unit)?) {
    val sentence = stringResource(R.string.share_empty, person.name)
    if (onFill == null) {
        Text(sentence, color = ColorPair.SECONDARY.foreground)
    } else {
        LinkRow(stringResource(R.string.share_fill_for, person.name), onFill, detail = sentence)
    }
}
