package mg.beef.app.feature.budget.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.menu.ui.ariary
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Trouver où manger avec une somme : la demande, puis une proposition à la fois. */
@Composable
fun BudgetPage(places: List<Place>, crew: Crew, here: GeoPoint?, viewModel: BudgetViewModel, exits: BudgetExits) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(places) { viewModel.follow(places) }
    BackHandler(enabled = uiState.request != null, onBack = viewModel::changeRequest)
    val proposal = uiState.proposal
    when {
        // La demande reste à l'écran pendant le calcul, trop court pour mériter une page.
        uiState.found == null -> BudgetFormPage(viewModel, uiState, crew, exits.onClose) { viewModel.ask(crew, here) }

        proposal != null -> BudgetProposal(proposal, uiState, crew, viewModel, exits)

        else -> NothingToPropose(uiState, viewModel)
    }
}

/** Plus aucun lieu : c'est la demande qu'il faut changer. */
@Composable
private fun NothingToPropose(uiState: BudgetUiState, viewModel: BudgetViewModel) {
    PageFrame(
        title = null,
        onClose = viewModel::changeRequest,
        action = { BeefButton(stringResource(R.string.budget_change), viewModel::changeRequest) }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            uiState.skipped?.let { SkippedNotice(it.name, viewModel::undoSkip) }
            Text(uiState.nothingSentence(), Modifier.semantics { heading() }, style = BeefText.screenTitle)
            Text(stringResource(R.string.budget_nothing_reason))
        }
    }
}

@Composable
private fun BudgetUiState.nothingSentence(): String {
    val budget = request?.budget ?: return ""
    val sentence = when {
        skipped == null && budget.isPerPerson -> R.string.budget_nothing_per_person
        skipped == null -> R.string.budget_nothing
        budget.isPerPerson -> R.string.budget_nothing_left_per_person
        else -> R.string.budget_nothing_left
    }
    return stringResource(sentence, ariary(budget.ariary))
}
