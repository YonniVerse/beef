package mg.beef.app.feature.choose.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.confirm
import mg.beef.app.core.ui.nameLines
import mg.beef.app.feature.choose.domain.PlaceDraw
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.fansSentence
import mg.beef.app.feature.place.ui.subtitle
import mg.beef.app.feature.place.ui.tone
import mg.beef.app.feature.session.domain.Crew

private const val FRAMES_TO_SETTLE = 3
private val SlipShape = RoundedCornerShape(30.dp)
private val SlipHeight = 340.dp
private val SlipStep = 366.dp

/** Le tirage : dix fiches défilent et s'arrêtent sur le lieu déjà choisi. Un toucher passe à la fin. */
@Composable
fun DrawStage(
    draw: PlaceDraw,
    crew: Crew,
    onClose: () -> Unit,
    onAgain: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onProposeOuting: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { }
            .background(ColorPair.BODY.background)
            .safeDrawingPadding()
    ) {
        key(draw) { Reel(draw, crew, onAgain, onOpenPlace, onProposeOuting) }
        RoundButton(
            icon = R.drawable.ic_close,
            description = stringResource(R.string.close_action),
            onClick = onClose,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun Reel(
    draw: PlaceDraw,
    crew: Crew,
    onAgain: () -> Unit,
    onOpenPlace: (String) -> Unit,
    onProposeOuting: (String) -> Unit
) {
    val end = draw.slips.lastIndex.toFloat()
    // Si le téléphone tourne après l'arrêt, le tirage ne se rejoue pas.
    var hasLanded by rememberSaveable { mutableStateOf(false) }
    val position = remember { Animatable(if (hasLanded) end else 0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val land = {
        hasLanded = true
        haptics.confirm()
    }
    LaunchedEffect(Unit) {
        if (hasLanded) return@LaunchedEffect
        if (BeefMotion.isAllowed()) {
            // Les fiches se composent d'abord : le mouvement partirait sinon en retard sur elles.
            repeat(FRAMES_TO_SETTLE) { withFrameNanos { } }
            position.animateTo(end, BeefMotion.reel)
        } else {
            position.snapTo(end)
        }
        land()
    }
    Column(Modifier.fillMaxSize()) {
        val result = stringResource(R.string.draw_result, draw.winner.name)
        Slips(draw.slips, crew, Modifier.weight(1f).spoken(result.takeIf { hasLanded })) { position.value }
        Box(Modifier.fillMaxWidth().padding(20.dp, 12.dp), contentAlignment = Alignment.Center) {
            // Posés d'avance sans se voir : ils gardent leur place, quelle que soit la taille du texte.
            DrawChoices(
                onSee = { onOpenPlace(draw.winner.id) },
                onAgain = onAgain,
                onPropose = { onProposeOuting(draw.winner.id) },
                modifier = if (hasLanded) Modifier else Modifier.alpha(0f).clearAndSetSemantics { }
            )
            if (!hasLanded) Text(stringResource(R.string.draw_skip), color = ColorPair.SECONDARY.foreground)
        }
    }
    val skip = {
        // Arrêter le mouvement annule aussi ce qui devait le suivre.
        scope.launch { position.snapTo(end) }
        land()
    }
    if (!hasLanded) SkipArea(skip)
}

@Composable
private fun DrawChoices(onSee: () -> Unit, onAgain: () -> Unit, onPropose: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        BeefButton(stringResource(R.string.draw_see), onSee)
        BeefButton(stringResource(R.string.draw_propose_outing), onPropose, style = ButtonStyle.QUIET)
        BeefButton(stringResource(R.string.draw_again), onAgain, style = ButtonStyle.QUIET)
    }
}

/** Les fiches qui défilent ne se lisent pas : TalkBack ne dit que le résultat. */
private fun Modifier.spoken(result: String?): Modifier = clearAndSetSemantics {
    if (result == null) return@clearAndSetSemantics
    liveRegion = LiveRegionMode.Polite
    contentDescription = result
}

/** Toutes les fiches sont posées d'avance ; seul leur déplacement se lit, au dessin. */
@Composable
private fun Slips(slips: List<Place>, crew: Crew, modifier: Modifier, position: () -> Float) {
    Box(modifier.fillMaxWidth().clipToBounds(), contentAlignment = Alignment.Center) {
        slips.forEachIndexed { index, place ->
            Slip(place, crew, Modifier.graphicsLayer { translationY = (index - position()) * SlipStep.toPx() })
        }
    }
}

@Composable
private fun Slip(place: Place, crew: Crew, modifier: Modifier) {
    Column(
        modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .height(SlipHeight)
            .clip(SlipShape)
            .background(ColorPair.FIELD.background)
    ) {
        PhotoOrInitial(place.photo, place.name, place.tone, Modifier.fillMaxWidth().weight(1f))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp), Arrangement.spacedBy(4.dp)) {
            Text(place.name, style = BeefText.sheetTitle, maxLines = nameLines(), overflow = TextOverflow.Ellipsis)
            Text(place.subtitle(), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (place.fanIds.isNotEmpty()) {
                Text(place.fansSentence(crew), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SkipArea(onSkip: () -> Unit) {
    val interactions = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .clickable(
                interactions,
                indication = null,
                onClickLabel = stringResource(R.string.draw_skip),
                onClick = onSkip
            )
    )
}
