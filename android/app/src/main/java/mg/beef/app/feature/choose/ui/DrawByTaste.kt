package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.SwitchRow
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.choose.domain.DrawRequest
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.namesTogether
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.FaceChoice
import mg.beef.app.feature.session.ui.FaceToggles
import mg.beef.app.feature.taste.domain.PlaceRequest
import mg.beef.app.feature.taste.domain.PlaceSuggestion

private val CardShape = RoundedCornerShape(28.dp)

/**
 * Les lieux qui peuvent sortir. [byTaste] est nul quand le hasard décide seul. [isReady] à faux : les goûts se
 * calculent encore. [littleKnownIds] : les personnes dont on sait trop peu.
 */
class DrawCandidates(
    val places: List<Place>,
    val byTaste: List<PlaceSuggestion>? = null,
    val isReady: Boolean = true,
    val littleKnownIds: List<String> = emptyList()
)

private fun DrawRequest.personIds(crew: Crew): List<String> =
    crew.members.map { it.id }.filter { it == crew.selfId || it in companionIds }

/** Garde l'ordre des [places] : ranger par goût laisserait deviner le résultat. */
@Composable
fun rememberTasteCandidates(
    places: List<Place>,
    uiState: ChooseUiState,
    crew: Crew,
    viewModel: TasteDrawViewModel
): DrawCandidates {
    val asked = remember(places, uiState.request, uiState.point, crew) {
        // Les bars ont déjà été écartés, ou voulus.
        TasteDrawRequest(places, PlaceRequest(uiState.request.personIds(crew), here = uiState.point, hasBars = true))
    }
    LaunchedEffect(viewModel, asked) { viewModel.ask(asked) }
    val answer by viewModel.answer.collectAsStateWithLifecycle()
    return remember(answer, asked) {
        val suggestions = answer?.takeIf { it.asked == asked }?.suggestions
        val fitting = suggestions?.fitting.orEmpty()
        val fittingIds = fitting.map { it.place.id }.toSet()
        DrawCandidates(
            places = if (suggestions == null) places else places.filter { it.id in fittingIds },
            byTaste = fitting,
            isReady = suggestions != null,
            // La phrase d'avant reste pendant le calcul, pour ne pas clignoter.
            littleKnownIds = answer?.suggestions?.littleKnownIds.orEmpty().filter { it in asked.request.personIds }
        )
    }
}

/** L'interrupteur, puis qui vient. Éteint, il ne reste que lui. */
@Composable
fun TasteChoice(
    request: DrawRequest,
    crew: Crew,
    littleKnownIds: List<String>,
    onAsk: (DrawRequest) -> Unit,
    onPlay: () -> Unit
) {
    Column(Modifier.padding(top = 14.dp)) {
        SwitchRow(
            label = stringResource(R.string.draw_by_taste),
            isOn = request.isByTaste,
            onChange = { onAsk(request.copy(isByTaste = it)) },
            modifier = Modifier
                .clip(CardShape)
                .background(ColorPair.FIELD.background)
                .padding(horizontal = 18.dp, vertical = 6.dp),
            reason = stringResource(R.string.draw_by_taste_reason)
        )
        if (!request.isByTaste) return@Column
        Section(stringResource(R.string.draw_who), topPadding = 24.dp) {
            val people = FaceChoice(crew.members, request.companionIds + crew.selfId, lockedId = crew.selfId)
            FaceToggles(people, crew, Modifier.padding(top = 6.dp)) { onAsk(request.withCompanion(it)) }
        }
        LittleKnown(littleKnownIds, crew, onPlay)
    }
}

private fun DrawRequest.withCompanion(id: String): DrawRequest =
    copy(companionIds = if (id in companionIds) companionIds - id else companionIds + id)

/** Le jeu ne s'ouvre d'ici que pour moi : personne ne répond à la place d'un autre. */
@Composable
private fun LittleKnown(ids: List<String>, crew: Crew, onPlay: () -> Unit) {
    if (ids.isEmpty()) return
    val isSelf = crew.selfId in ids
    val others = crew.members.filter { it.id in ids && it.id != crew.selfId }.map { it.name }
    val names = others.singleOrNull() ?: others.takeIf { it.isNotEmpty() }?.let { namesTogether(it) }.orEmpty()
    val sentence = when {
        others.isEmpty() -> stringResource(R.string.draw_unknown_self)
        isSelf -> stringResource(R.string.draw_unknown_all, names)
        else -> stringResource(R.string.draw_unknown_others, names)
    }
    Text(
        text = sentence,
        modifier = Modifier.padding(top = 20.dp).semantics { liveRegion = LiveRegionMode.Polite },
        color = ColorPair.SECONDARY.foreground
    )
    if (isSelf) TextLink(stringResource(R.string.game_start), onPlay)
}
