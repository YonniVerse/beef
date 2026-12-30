package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.Reveal
import mg.beef.app.feature.meal.domain.toReveal
import mg.beef.app.feature.meal.domain.verdict
import mg.beef.app.feature.menu.ui.formatScore
import mg.beef.app.feature.session.domain.Crew

private val AverageRise = 14.dp

/** Révélation des notes, jouée une fois par repas quand la personne la demande. */
@Composable
fun RevealScreen(meal: Meal, crew: Crew, onSeen: () -> Unit, onClose: () -> Unit) {
    val reveal = remember(meal.id) { meal.toReveal() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val timeline = remember(meal.id) { RevealTimeline(scope, haptics, reveal.cards.size, onSeen) }
    val touches = remember { MutableInteractionSource() }
    val isWaiting = timeline.phase == RevealPhase.WAITING
    PageFrame(
        title = null,
        onClose = onClose,
        modifier = Modifier.clickable(
            touches,
            indication = null,
            enabled = timeline.phase == RevealPhase.RUNNING,
            onClick = timeline::skip
        ),
        action = { RevealButtons(timeline, onClose) }
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            RevealHeading(meal, timeline.phase == RevealPhase.DONE)
            RevealTable(reveal, meal.photos.firstOrNull()?.thumbnail, meal.placeName, crew, timeline)
            Box(contentAlignment = Alignment.CenterStart) {
                // Déjà posée, sans se voir ni se lire : rien ne bouge autour quand elle arrive.
                AverageLine(reveal, crew, Modifier.readIf(!isWaiting).arriving(timeline))
                RatedCount(reveal, Modifier.shownIf(isWaiting))
            }
            reveal.gain?.let { GainLine(it, Modifier.readIf(!isWaiting).arriving(timeline)) }
        }
    }
}

/** Arrive avec la moyenne, en remontant un peu. */
private fun Modifier.arriving(timeline: RevealTimeline): Modifier = graphicsLayer {
    val shown = timeline.average.value
    alpha = shown.coerceIn(0f, 1f)
    translationY = (1f - shown) * AverageRise.toPx()
}

/** Les boutons sont prêts d'avance : mesurer un texte neuf au moment de l'appui retarderait les visages. */
@Composable
private fun RevealButtons(timeline: RevealTimeline, onClose: () -> Unit) = Box {
    val phase = timeline.phase
    BeefButton(
        text = stringResource(R.string.reveal_back),
        onClick = onClose,
        modifier = Modifier.shownIf(phase == RevealPhase.DONE),
        isEnabled = phase == RevealPhase.DONE,
        style = ButtonStyle.QUIET
    )
    BeefButton(
        text = stringResource(R.string.reveal_skip),
        onClick = timeline::skip,
        modifier = Modifier.shownIf(phase == RevealPhase.RUNNING),
        isEnabled = phase == RevealPhase.RUNNING,
        style = ButtonStyle.QUIET
    )
    BeefButton(
        text = stringResource(R.string.reveal_open),
        onClick = timeline::play,
        modifier = Modifier.shownIf(phase == RevealPhase.WAITING),
        isEnabled = phase == RevealPhase.WAITING
    )
}

private fun Modifier.readIf(isRead: Boolean): Modifier = if (isRead) this else clearAndSetSemantics { }

/** Sans quitter l'écran : il garde sa place et reste mesuré. Passé dessous, il ne prend pas l'appui de l'autre. */
private fun Modifier.shownIf(isShown: Boolean): Modifier =
    zIndex(if (isShown) 1f else 0f).readIf(isShown).graphicsLayer { alpha = if (isShown) 1f else 0f }

/** La question, puis ce que les notes racontent. Les deux gardent leur place : la table ne saute pas. */
@Composable
private fun RevealHeading(meal: Meal, isDone: Boolean) {
    val dish = remember(meal.id) { meal.people.flatMap { it.dishes }.distinctBy { it.id }.singleOrNull() }
    val question = if (dish == null) {
        stringResource(R.string.reveal_question)
    } else {
        stringResource(R.string.rating_dish_title, dish.name)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box {
            Text(question, Modifier.shownIf(!isDone).semantics { heading() }, style = BeefText.sheetTitle)
            val verdict = remember(meal.id) { meal.verdict() }
            Text(verdict.text(), Modifier.shownIf(isDone).semantics { heading() }, style = BeefText.sheetTitle)
        }
        val moment = stringResource(R.string.outing_moment, meal.placeName, meal.eatenAt.dayInSentence())
        Text(moment, color = ColorPair.SECONDARY.foreground)
    }
}

@Composable
private fun RatedCount(reveal: Reveal, modifier: Modifier) {
    val count = reveal.cards.count { it.score != null }
    Text(pluralStringResource(R.plurals.reveal_ready, count, count), modifier, style = BeefText.action)
}

@Composable
private fun AverageLine(reveal: Reveal, crew: Crew, modifier: Modifier) {
    val average = reveal.average ?: return
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text(formatScore(average), style = BeefText.placeTitle)
        Column {
            Text(stringResource(R.string.reveal_average), style = BeefText.label)
            reveal.details(crew.selfId).forEach { Text(it, color = ColorPair.SECONDARY.foreground) }
        }
    }
}

/** Qui se distingue, puis qui manque. */
@Composable
private fun Reveal.details(selfId: String): List<String> {
    val outsider = outsider?.let {
        if (it.userId == selfId) {
            stringResource(R.string.reveal_outsider_self)
        } else {
            stringResource(R.string.reveal_outsider, it.name)
        }
    }
    val favorite = favorite?.let {
        if (it.userId == selfId) {
            stringResource(R.string.reveal_favorite_self)
        } else {
            stringResource(R.string.reveal_favorite, it.name)
        }
    }
    val missing = cards.filter { it.score == null }.map { stringResource(R.string.reveal_missing, it.name) }
    return listOfNotNull(outsider ?: favorite) + missing
}
