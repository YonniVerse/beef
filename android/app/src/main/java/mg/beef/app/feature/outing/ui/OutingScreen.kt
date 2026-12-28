package mg.beef.app.feature.outing.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.SegmentStyle
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.outing.domain.OutingAnswer
import mg.beef.app.feature.outing.domain.PlannedOuting
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

private const val TITLE_HEIGHT_SHARE = 0.33f
private const val PHOTO_SCROLL_SHARE = 0.55f
private val MaxTitleTop = 280.dp
private val PhotoBelowTitle = 130.dp
private val TitleTopWithoutPhoto = 96.dp

class OutingActions(
    val onClose: () -> Unit,
    val onAnswer: (OutingAnswer) -> Unit,
    val onChange: () -> Unit,
    val onCancel: () -> Unit,
    val onRecordMeal: () -> Unit
)

/** Une sortie prévue, à la couleur de son lieu : quand, qui vient, et ce que le moment demande de faire. */
@Composable
fun OutingScreen(
    outing: PlannedOuting,
    place: Place?,
    crew: Crew,
    today: LocalDate,
    actions: OutingActions,
    modifier: Modifier = Modifier
) {
    val tone = listOfNotNull(place).toneOf(outing.placeId)
    val tint = rememberPhoto(place?.photo)?.tint ?: tone
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val titleTop = when (place?.photo) {
        null -> TitleTopWithoutPhoto
        else -> minOf(MaxTitleTop, windowHeight * TITLE_HEIGHT_SHARE)
    }
    val scroll = rememberScrollState()
    val sides = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    LightSystemIcons()
    Box(modifier.fillMaxSize().background(tint)) {
        OutingPhoto(place, tint, titleTop) { scroll.value * PHOTO_SCROLL_SHARE }
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).verticalScroll(scroll)) {
                Spacer(Modifier.height(titleTop))
                OutingHeading(outing, place, crew, today, Modifier.photoScrim(tint).windowInsetsPadding(sides))
                Column(Modifier.background(tint).windowInsetsPadding(sides).padding(horizontal = 20.dp)) {
                    AnswerChoice(outing.answers[crew.selfId], actions.onAnswer)
                    OutingMembers(outing, crew, Modifier.padding(top = 14.dp))
                    OutingLinks(outing, crew, actions)
                }
            }
            RecordMealButton(
                isDue = outing.isDue(today),
                onRecordMeal = actions.onRecordMeal,
                modifier = Modifier.windowInsetsPadding(sides).navigationBarsPadding()
            )
        }
        RoundButton(
            icon = R.drawable.ic_close,
            description = stringResource(R.string.close_action),
            onClick = actions.onClose,
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun OutingPhoto(place: Place?, tint: Color, titleTop: Dp, scrolled: () -> Float) {
    if (place?.photo == null) return
    // La vignette, déjà là, attend la grande.
    val isLargeReady = rememberPhoto(place.largePhoto) != null
    PhotoOrInitial(
        path = if (isLargeReady) place.largePhoto else place.photo,
        name = place.name,
        tone = tint,
        modifier = Modifier
            .fillMaxWidth()
            .height(titleTop + PhotoBelowTitle)
            .graphicsLayer { translationY = -scrolled() }
    )
}

@Composable
private fun OutingHeading(outing: PlannedOuting, place: Place?, crew: Crew, today: LocalDate, modifier: Modifier) {
    val moment = if (outing.plannedAt.toLocalDate() == today) {
        stringResource(R.string.outing_today, outing.plannedAt.unbrokenHour())
    } else {
        outing.plannedAt.momentText()
    }
    Column(modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 18.dp)) {
        Text(
            text = listOfNotNull(place).outingTitle(outing.placeId),
            color = TintedPage.text,
            style = BeefText.screenTitle,
            modifier = Modifier.semantics { heading() }
        )
        Text(moment, Modifier.padding(top = 6.dp), color = TintedPage.text)
        outing.authorSentence(crew)?.let { Text(it, Modifier.padding(top = 6.dp), color = TintedPage.text) }
    }
}

/** Rien n'est coché d'avance : le silence n'est pas une réponse. */
@Composable
private fun AnswerChoice(answer: OutingAnswer?, onAnswer: (OutingAnswer) -> Unit) = Segments(
    labels = OutingAnswer.entries.map { stringResource(it.choice) },
    selected = answer?.ordinal,
    onSelect = { onAnswer(OutingAnswer.entries[it]) },
    modifier = Modifier.padding(top = 4.dp),
    style = SegmentStyle.ON_TINT
)

/** Avant le jour venu, seule la place de la barre du téléphone reste en bas. */
@Composable
private fun RecordMealButton(isDue: Boolean, onRecordMeal: () -> Unit, modifier: Modifier) {
    if (!isDue) return Spacer(modifier)
    BeefButton(
        text = stringResource(R.string.outing_record_meal),
        onClick = onRecordMeal,
        modifier = modifier.padding(horizontal = 20.dp, vertical = 14.dp),
        style = ButtonStyle.ON_TINT
    )
}

/** Gestes rares, en retrait sous les réponses : ils défilent avec la page. */
@Composable
private fun OutingLinks(outing: PlannedOuting, crew: Crew, actions: OutingActions) {
    FlowRow(Modifier.padding(top = 10.dp, bottom = 12.dp)) {
        OutingLink(stringResource(R.string.outing_edit_action), actions.onChange)
        if (outing.canCancel(crew)) OutingLink(stringResource(R.string.outing_cancel_action), actions.onCancel)
    }
}

@Composable
private fun OutingLink(text: String, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(end = 20.dp)
    ) {
        Text(text, color = TintedPage.text)
    }
}
