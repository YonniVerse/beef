package mg.beef.app.feature.budget.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RowDivider
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestion
import mg.beef.app.feature.taste.domain.SuggestedPlate
import mg.beef.app.feature.taste.domain.SuggestionReason
import mg.beef.app.feature.taste.ui.sentence

private val NoticeShape = RoundedCornerShape(24.dp)
private val FaceSize = 44.dp

/** Le lieu, pourquoi lui, quoi commander et pour combien. */
@Composable
fun ProposalText(proposal: PlaceSuggestion, crew: Crew, request: PlaceRequest?) {
    Column {
        Text(
            text = proposal.place.name,
            // Une nouvelle proposition se lit sans qu'on la cherche.
            modifier = Modifier.semantics {
                heading()
                liveRegion = LiveRegionMode.Polite
            },
            style = BeefText.screenTitle
        )
        // Ce qui reste du budget est déjà écrit à côté du total.
        proposal.reasons.firstOrNull { it !is SuggestionReason.UnderBudget }?.let {
            Text(it.sentence(crew), Modifier.padding(top = 8.dp), style = BeefText.action)
        }
        if (proposal.plates.isEmpty()) {
            Text(stringResource(R.string.budget_no_menu), Modifier.padding(top = 18.dp))
            return@Column
        }
        PizzaCount(proposal, request?.personIds.orEmpty().size)
        proposal.plates.forEach { PlateRow(it, crew) }
        TotalRow(proposal, request)
    }
}

@Composable
private fun PizzaCount(proposal: PlaceSuggestion, personCount: Int) {
    val count = proposal.plates.size
    if (proposal.plates.none { it.isShared }) {
        Spacer(Modifier.height(8.dp))
        return
    }
    Text(
        text = pluralStringResource(R.plurals.budget_pizzas, count, count, personCountText(personCount)),
        modifier = Modifier.padding(top = 22.dp).semantics { heading() },
        style = BeefText.cardTitle
    )
}

@Composable
private fun PlateRow(plate: SuggestedPlate, crew: Crew) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }.padding(vertical = 14.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(plate.dish.name, style = BeefText.action)
            Text(plate.detail(), color = ColorPair.SECONDARY.foreground)
            plate.doubtSentence()?.let { Text(it, Modifier.padding(top = 2.dp)) }
        }
        MemberFaces(crew.members.filter { it.id in plate.personIds }, crew, size = FaceSize)
    }
    RowDivider()
}

@Composable
private fun TotalRow(proposal: PlaceSuggestion, request: PlaceRequest?) {
    FlowRow(
        horizontalArrangement = Arrangement.SpaceBetween,
        itemVerticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
    ) {
        Text(proposal.totalSentence(), Modifier.padding(end = 12.dp), style = BeefText.action)
        request?.leftSentence(proposal.total)?.let { Text(it, color = ColorPair.SECONDARY.foreground) }
    }
}

/** Ce qu'est devenu le lieu passé, et de quoi le reprendre. */
@Composable
fun SkippedNotice(placeName: String, onUndo: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().background(ColorPair.FIELD.background, NoticeShape).padding(start = 18.dp)
    ) {
        Text(
            text = stringResource(R.string.budget_skipped, placeName),
            modifier = Modifier.weight(1f).padding(vertical = 13.dp).semantics { liveRegion = LiveRegionMode.Polite },
            color = ColorPair.FIELD.foreground
        )
        Text(
            text = stringResource(R.string.budget_undo),
            modifier = Modifier.pressable(onUndo).heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 13.dp),
            color = ColorPair.FIELD.foreground,
            style = BeefText.label
        )
    }
}

/** On me connaît trop peu pour bien choisir : le jeu des goûts y remédie. */
@Composable
fun TastesInvitation(onTellTastes: () -> Unit) {
    Column {
        Text(stringResource(R.string.budget_little_known), color = ColorPair.SECONDARY.foreground)
        TextLink(stringResource(R.string.budget_tell_tastes), onTellTastes)
    }
}
