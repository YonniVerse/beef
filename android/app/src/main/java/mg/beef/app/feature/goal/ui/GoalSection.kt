package mg.beef.app.feature.goal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SectionAction
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.goal.domain.Goal
import mg.beef.app.feature.goal.domain.GoalPlan
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.tone
import mg.beef.app.feature.session.domain.Crew

private val GoalShape = RoundedCornerShape(30.dp)
private val PlaceShape = RoundedCornerShape(24.dp)

/**
 * Les objectifs de la bande. Un appui sur l'un d'eux le change ou le retire. Une bande trop petite n'en choisit
 * pas.
 */
@Composable
fun GoalSection(
    uiState: GoalsUiState,
    crew: Crew,
    places: List<Place>,
    actions: GoalActions,
    modifier: Modifier = Modifier
) {
    var isAdding by rememberSaveable { mutableStateOf(false) }
    var editedId by rememberSaveable { mutableStateOf<String?>(null) }
    val add = SectionAction(R.string.goals_add, {
        isAdding = true
    }).takeIf { crew.isReady && uiState.goals.isNotEmpty() }
    Section(stringResource(R.string.goals_title), modifier, action = add) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (uiState.goals.isEmpty()) NoGoal(canAdd = crew.isReady, onAdd = { isAdding = true })
            uiState.goals.forEach { goal -> GoalCard(goal, uiState, crew, places, onOpen = { editedId = goal.id }) }
        }
    }
    val edited = uiState.goals.find { it.id == editedId }
    if (!isAdding && edited == null) return
    val close = {
        isAdding = false
        editedId = null
    }
    val wrapped = GoalActions(
        onSave = { goal, plan ->
            close()
            actions.onSave(goal, plan)
        },
        onRemove = { goal ->
            close()
            actions.onRemove(goal)
        }
    )
    GoalSheet(edited, uiState.goals, places, wrapped, onDismiss = close)
}

@Composable
private fun NoGoal(canAdd: Boolean, onAdd: () -> Unit) {
    val text = if (canAdd) R.string.goals_empty else R.string.crew_too_small_goals
    Text(stringResource(text), color = ColorPair.SECONDARY.foreground)
    if (canAdd) BeefButton(stringResource(R.string.goal_choose), onAdd)
}

@Composable
private fun GoalCard(goal: Goal, uiState: GoalsUiState, crew: Crew, places: List<Place>, onOpen: () -> Unit) {
    val change = stringResource(R.string.goal_change_title)
    val card = Modifier
        .fillMaxWidth()
        .pressable(onOpen)
        .semantics { onClick(change, action = null) }
        .clip(GoalShape)
        .background(ColorPair.FIELD.background)
        .padding(20.dp)
    val sentence = goal.sentence(places, uiState.nextOutingAt)
    val progress = goal.progress
    when (val plan = goal.plan) {
        is GoalPlan.Card -> {
            val place = places.find { it.id == plan.placeId }
            PictureCard(card, picture = { place?.let { PlacePicture(it) } }) {
                GoalWords(plan.title(places), sentence)
                if (progress != null && progress.total > 0) GoalBar(progress.fraction, ColorPair.PROGRESS.foreground)
            }
        }

        is GoalPlan.Outings -> {
            val meals = plan.countedMeals(uiState.meals, crew.members.map { it.id }.toSet(), LocalDate.now())
            val plates = @Composable { progress?.let { GoalPlates(it, meals, places) } }
            if (plan.target == 1) {
                PictureCard(card, picture = { plates() }) { GoalWords(plan.title(places), sentence) }
                return
            }
            Column(card, Arrangement.spacedBy(16.dp)) {
                Column { GoalWords(plan.title(places), sentence) }
                if (plan.target <= MAX_PLATES) {
                    plates()
                } else {
                    progress?.let { GoalBar(it.fraction, ColorPair.FIELD.foreground) }
                }
            }
        }
    }
}

/** L'image à côté du texte, ou au-dessus quand le texte est agrandi. */
@Composable
private fun PictureCard(modifier: Modifier, picture: @Composable () -> Unit, words: @Composable () -> Unit) {
    if (isLargeText()) {
        Column(modifier, Arrangement.spacedBy(16.dp)) {
            picture()
            Column { words() }
        }
    } else {
        Row(modifier, Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            picture()
            Column(Modifier.weight(1f)) { words() }
        }
    }
}

@Composable
private fun PlacePicture(place: Place) = PhotoOrInitial(
    path = place.photo,
    name = place.name,
    tone = place.tone,
    modifier = Modifier.size(PlateSize).clip(PlaceShape),
    size = PhotoSize.MEDIUM,
    initialStyle = BeefText.screenTitle
)

@Composable
private fun GoalWords(title: String, sentence: String) {
    Text(title, color = ColorPair.FIELD.foreground, style = BeefText.cardTitle)
    Text(sentence, Modifier.padding(top = 4.dp), color = ColorPair.SECONDARY_FIELD.foreground)
}

@Composable
private fun GoalBar(fraction: Float, color: Color) =
    ProgressBar(fraction, color, ColorPair.PROGRESS.background, Modifier.padding(top = 12.dp))
