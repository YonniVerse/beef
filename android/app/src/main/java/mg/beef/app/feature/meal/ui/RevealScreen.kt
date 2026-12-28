package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.meal.domain.Meal
import mg.beef.app.feature.meal.domain.Reveal
import mg.beef.app.feature.meal.domain.toReveal
import mg.beef.app.feature.menu.ui.formatScore

private const val PHOTO_HEIGHT_SHARE = 0.55f
private const val DIMMED = 0.6f
private const val HIDDEN_AVERAGE_SCALE = 0.9f
private const val START_PHOTO_SCALE = 1.08f
private val AverageRise = 14.dp

/** Révélation des notes, jouée une fois par repas quand la personne la demande. */
@Composable
fun RevealScreen(meal: Meal, onSeen: () -> Unit, onClose: () -> Unit) {
    val reveal = remember(meal.id) { meal.toReveal() }
    val photo = meal.photos.firstOrNull()?.thumbnail
    val tint = rememberPhoto(photo)?.tint ?: PlaceTones.restaurant
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val timeline =
        remember(meal.id) { RevealTimeline(scope, haptics, reveal.cards.map { it.userId == meal.selfId }, onSeen) }
    val touches = remember { MutableInteractionSource() }
    LightSystemIcons()
    Box(
        Modifier
            .fillMaxSize()
            .background(tint)
            .clickable(
                touches,
                indication = null,
                enabled = timeline.phase == RevealPhase.RUNNING,
                onClick = timeline::skip
            )
    ) {
        PhotoOrInitial(
            path = photo,
            name = meal.placeName,
            tone = tint,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(PHOTO_HEIGHT_SHARE).graphicsLayer {
                scaleX = START_PHOTO_SCALE + (1f - START_PHOTO_SCALE) * timeline.average.value
                scaleY = scaleX
            }
        )
        Box(Modifier.fillMaxSize().drawBehind { drawRect(Color.Black, alpha = timeline.dimming.value * DIMMED) })
        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState(), reverseScrolling = true)
        ) {
            RevealContent(meal, reveal, timeline, tint, onClose)
        }
    }
}

@Composable
private fun RevealContent(meal: Meal, reveal: Reveal, timeline: RevealTimeline, tint: Color, onClose: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .photoScrim(tint)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        RevealHeading(meal)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            reveal.cards.forEachIndexed { index, card -> RevealCardView(card, meal.selfId, timeline.turns[index]) }
        }
        val isWaiting = timeline.phase == RevealPhase.WAITING
        Box(contentAlignment = Alignment.CenterStart) {
            // Déjà posée, sans se voir ni se lire : rien ne bouge autour quand elle arrive.
            AverageLine(reveal, timeline, if (isWaiting) Modifier.clearAndSetSemantics { } else Modifier)
            if (isWaiting) RatedCount(reveal)
        }
        BeefButton(
            text = stringResource(if (isWaiting) R.string.reveal_open else R.string.reveal_back),
            onClick = if (isWaiting) timeline::play else onClose,
            isEnabled = timeline.phase != RevealPhase.RUNNING,
            style = ButtonStyle.ON_TINT
        )
    }
}

@Composable
private fun RevealHeading(meal: Meal) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = meal.placeName,
            modifier = Modifier.semantics { heading() },
            color = TintedPage.text,
            style = BeefText.screenTitle
        )
        Text(meal.eatenAt.dayText(), color = TintedPage.text)
    }
}

@Composable
private fun RatedCount(reveal: Reveal) {
    val count = reveal.cards.count { it.score != null }
    Text(pluralStringResource(R.plurals.reveal_ready, count, count), color = TintedPage.text, style = BeefText.action)
}

@Composable
private fun AverageLine(reveal: Reveal, timeline: RevealTimeline, modifier: Modifier) {
    val average = reveal.average ?: return
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.graphicsLayer {
            val shown = timeline.average.value
            alpha = shown.coerceIn(0f, 1f)
            translationY = (1f - shown) * AverageRise.toPx()
            scaleX = HIDDEN_AVERAGE_SCALE + (1f - HIDDEN_AVERAGE_SCALE) * shown
            scaleY = scaleX
        }
    ) {
        Text(formatScore(average), color = TintedPage.text, style = BeefText.placeTitle)
        Column {
            Text(stringResource(R.string.reveal_average), color = TintedPage.text)
            reveal.favorite?.let {
                Text(stringResource(R.string.reveal_favorite, it.name), color = TintedPage.text)
            }
        }
    }
}
