package mg.beef.app.feature.budget.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.windowSize
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.taste.domain.PlaceSuggestion

private val HeroHeight = 290.dp
private const val HERO_SHARE = 0.4f
private val HeaderHeight = 68.dp

/** Un lieu proposé, avec quoi y prendre et pourquoi. Sa photo occupe le haut, comme sur la page d'un repas. */
@Composable
fun BudgetProposal(
    proposal: PlaceSuggestion,
    uiState: BudgetUiState,
    crew: Crew,
    viewModel: BudgetViewModel,
    exits: BudgetExits
) {
    val place = proposal.place
    val hero = if (place.photo == null) 0.dp else minOf(HeroHeight, windowSize().height * HERO_SHARE)
    val scroll = rememberScrollState()
    LaunchedEffect(place.id) { scroll.scrollTo(0) }
    // L'écran du dessous reste vivant : aucun appui ne doit l'atteindre.
    Column(Modifier.fillMaxSize().pointerInput(Unit) { }.background(ColorPair.BODY.background)) {
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxSize().arriveAfterSkip(place.id).verticalScroll(scroll)) {
                PlaceHero(place, hero)
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.sidePadding().padding(top = if (hero == 0.dp) 4.dp else 18.dp, bottom = 12.dp)
                ) {
                    uiState.skipped?.let { SkippedNotice(it.name, viewModel::undoSkip) }
                    ProposalText(proposal, crew, uiState.request)
                    if (crew.selfId in uiState.found?.littleKnownIds.orEmpty()) TastesInvitation(exits.onTellTastes)
                }
            }
            HeaderCover(scroll, hero)
            RoundButton(
                icon = R.drawable.ic_close,
                description = stringResource(R.string.budget_back),
                onClick = viewModel::changeRequest,
                modifier = Modifier
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                    )
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
        ProposalButtons(onSkip = { viewModel.skip(place) }, onGo = { exits.onOpenPlace(place.id) })
    }
}

@Composable
private fun Modifier.sidePadding(): Modifier =
    fillMaxWidth().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .padding(horizontal = 20.dp)

/** La suivante arrive du côté : c'est « Pas ce soir » qui l'a fait venir. Revenir sur la page ne rejoue rien. */
@Composable
private fun Modifier.arriveAfterSkip(placeId: String): Modifier {
    var shownId by rememberSaveable { mutableStateOf(placeId) }
    val isMotionAllowed = BeefMotion.isAllowed()
    val offset = remember(placeId) { Animatable(if (placeId != shownId && isMotionAllowed) 1f else 0f) }
    LaunchedEffect(offset) {
        shownId = placeId
        offset.animateTo(0f, BeefMotion.surface())
    }
    return graphicsLayer { translationX = offset.value * size.width }
}

@Composable
private fun PlaceHero(place: Place, height: Dp) {
    if (height == 0.dp) {
        Spacer(Modifier.statusBarsPadding().height(HeaderHeight))
        return
    }
    PhotoOrInitial(
        path = place.largePhoto ?: place.photo,
        name = place.name,
        tone = ColorPair.FIELD.background,
        modifier = Modifier.fillMaxWidth().height(height)
    )
}

/** Une fois la photo passée, le texte ne défile ni derrière l'heure du téléphone, ni derrière la croix. */
@Composable
private fun HeaderCover(scroll: ScrollState, hero: Dp) {
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current)
    val heroEnd = with(LocalDensity.current) { (hero - HeaderHeight).roundToPx() } - statusBar
    val isOverPhoto by remember(heroEnd) { derivedStateOf { scroll.value < heroEnd } }
    if (isOverPhoto) {
        LightSystemIcons()
        return
    }
    Spacer(Modifier.fillMaxWidth().background(ColorPair.BODY.background).statusBarsPadding().height(HeaderHeight))
}

@Composable
private fun ProposalButtons(onSkip: () -> Unit, onGo: () -> Unit) {
    val placed = Modifier.sidePadding().navigationBarsPadding().padding(vertical = 12.dp)
    val skip = @Composable { modifier: Modifier ->
        BeefButton(stringResource(R.string.budget_skip), onSkip, modifier, style = ButtonStyle.QUIET)
    }
    val go = @Composable { modifier: Modifier -> BeefButton(stringResource(R.string.budget_go), onGo, modifier) }
    if (isLargeText()) {
        Column(placed, Arrangement.spacedBy(10.dp)) {
            go(Modifier)
            skip(Modifier)
        }
    } else {
        Row(placed, Arrangement.spacedBy(10.dp)) {
            skip(Modifier.weight(1f))
            go(Modifier.weight(1f))
        }
    }
}
