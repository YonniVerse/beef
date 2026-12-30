package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ChoiceChip
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.SegmentStyle
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Une sortie prévue : quand, où, et la table qui se remplit à mesure que le groupe répond. */
@Composable
fun OutingScreen(
    outing: PlannedOuting,
    place: Place?,
    crew: Crew,
    today: LocalDate,
    actions: OutingActions,
    modifier: Modifier = Modifier
) = PageFrame(
    title = null,
    onClose = actions.onClose,
    modifier = modifier,
    trailing = {
        ChoiceChip(
            label = stringResource(R.string.meal_edit),
            isSelected = false,
            modifier = Modifier.clickable(role = Role.Button, onClick = actions.onChange)
        )
    },
    action = {
        // Avant le jour venu, il n'y a pas encore de repas à ajouter.
        if (outing.isDue(today)) BeefButton(stringResource(R.string.outing_record_meal), actions.onRecordMeal)
    }
) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        OutingHeading(outing, place, crew, today)
        OutingTable(outing, place, crew)
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(bottom = 14.dp).semantics(mergeDescendants = true) {
                liveRegion = LiveRegionMode.Polite
            }
        ) {
            Text(outing.comingSentence(crew), style = BeefText.cardTitle)
            Text(outing.othersSentence(crew), color = ColorPair.SECONDARY.foreground)
        }
        AnswerChoice(outing.answers[crew.selfId], actions.onAnswer)
        if (outing.canCancel(crew)) {
            TextLink(stringResource(R.string.outing_cancel_action), actions.onCancel, Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun OutingHeading(outing: PlannedOuting, place: Place?, crew: Crew, today: LocalDate) {
    val moment = if (outing.plannedAt.toLocalDate() == today) {
        stringResource(R.string.outing_today, outing.plannedAt.unbrokenHour())
    } else {
        outing.plannedAt.momentText()
    }
    Column(Modifier.fillMaxWidth()) {
        Text(moment, Modifier.semantics { heading() }, style = BeefText.sheetTitle)
        val name = listOfNotNull(place).outingTitle(outing.placeId)
        Text(name, Modifier.padding(top = 6.dp), style = BeefText.label)
        outing.authorSentence(crew)?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
    }
}

/** Sans réponse, rien n'est coché : le silence n'est pas une réponse. */
@Composable
private fun AnswerChoice(answer: OutingAnswer?, onAnswer: (OutingAnswer) -> Unit) = Segments(
    labels = OutingAnswer.entries.map { stringResource(it.choice) },
    selected = answer?.ordinal,
    onSelect = { onAnswer(OutingAnswer.entries[it]) },
    style = SegmentStyle.LONG
)
