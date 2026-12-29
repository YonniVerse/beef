package mg.beef.app.feature.meal.ui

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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.Section
import mg.beef.app.feature.meal.domain.MealDraft
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.FaceChoice
import mg.beef.app.feature.session.ui.FaceToggles

/** Où, quand, comment, et surtout avec qui. Le lieu est déjà proposé : il ne reste d'ordinaire que les visages. */
@Composable
fun CircumstancesStep(
    draft: MealDraft,
    texts: CircumstanceTexts,
    crew: Crew,
    onChange: ((MealDraft) -> MealDraft) -> Unit,
    onPick: (Picking) -> Unit,
    onRestart: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Text(
            text = texts.placeName ?: stringResource(R.string.record_place_missing_title),
            modifier = Modifier.semantics { heading() },
            style = BeefText.placeTitle
        )
        CircumstancePills(draft, texts.placeName, onChange, onPickPlace = { onPick(Picking.PLACE) })
        Section(stringResource(R.string.record_people_title), topPadding = 14.dp) {
            val people = FaceChoice(crew.members, draft.participantIds, lockedId = draft.authorId)
            FaceToggles(people, crew, Modifier.padding(top = 8.dp)) { id -> onChange { it.togglePerson(id) } }
        }
        if (draft.mode != MealMode.ON_SITE) {
            ExtrasFields(
                mode = draft.mode,
                extras = draft.extras,
                spotName = texts.spotName,
                onChange = { edit -> onChange { it.copy(extras = edit(it.extras)) } },
                onPickSpot = { onPick(Picking.SPOT) }
            )
        }
        if (draft.shares.isNotEmpty()) {
            BeefButton(stringResource(R.string.record_restart), onRestart, style = ButtonStyle.QUIET)
        }
    }
}
