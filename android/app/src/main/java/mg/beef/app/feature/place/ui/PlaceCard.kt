package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.nameLines
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.MemberFaces

val CardRadius = 30.dp

/** Le cœur ne couvre pas le nom quand la photo est à gauche. */
private val HeartSpace = 48.dp
private const val CARD_PRESSED_SCALE = 0.985f

/** Position d'une fiche, lue seulement au moment de l'appui : la suivre redessinerait à chaque image du défilement. */
class CardBounds {
    var coordinates: LayoutCoordinates? = null

    fun current(): Rect? = coordinates?.takeIf { it.isAttached }?.boundsInRoot()
}

/** Fiche d'un lieu. [isCompact] met la photo à gauche quand la hauteur manque ; sans photo, la fiche est plus basse. */
@Composable
fun PlaceCard(
    place: Place,
    crew: Crew,
    isCompact: Boolean,
    onOpen: (Rect?) -> Unit,
    onFavorite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bounds = remember { CardBounds() }
    val surface = modifier
        .fillMaxWidth()
        .onPlaced { bounds.coordinates = it }
        .pressable(onClick = { onOpen(bounds.current()) }, pressedScale = CARD_PRESSED_SCALE)
        .shadow(10.dp, RoundedCornerShape(CardRadius))
        .background(ColorPair.BODY.background)
    Box(surface) {
        if (place.photo == null) {
            CardText(place, Modifier.padding(end = HeartSpace))
        } else if (isCompact) {
            Row(Modifier.height(112.dp), verticalAlignment = Alignment.CenterVertically) {
                PhotoOrInitial(place.photo, place.name, place.tone, Modifier.size(112.dp), PhotoSize.MEDIUM)
                CardText(place, Modifier.padding(end = HeartSpace), lines = 1)
            }
        } else {
            Column {
                PhotoOrInitial(place.photo, place.name, place.tone, Modifier.fillMaxWidth().height(128.dp))
                CardText(place)
            }
            val fans = place.fansIn(crew)
            if (fans.isNotEmpty()) MemberFaces(fans, crew, Modifier.padding(17.dp))
        }
        FavoriteButton(place.isFavorite, onFavorite, Modifier.align(Alignment.TopEnd).padding(10.dp))
    }
}

@Composable
private fun CardText(place: Place, modifier: Modifier = Modifier, lines: Int = nameLines()) {
    Column(modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp)) {
        Text(place.name, style = BeefText.cardTitle, maxLines = lines, overflow = TextOverflow.Ellipsis)
        Text(
            text = place.subtitle(),
            color = ColorPair.SECONDARY.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
        )
        CardProgress(place, lines)
    }
}

@Composable
private fun CardProgress(place: Place, lines: Int) {
    if (place.dishes.isEmpty()) {
        Text(stringResource(R.string.menu_missing), style = BeefText.label, maxLines = lines)
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = pluralStringResource(
                R.plurals.tasted_short,
                place.tastedCount,
                place.tastedCount,
                place.countedCount
            ),
            style = BeefText.label,
            maxLines = 1
        )
        ProgressBar(place.tastedShare, ColorPair.PROGRESS.foreground, ColorPair.PROGRESS.background)
    }
}
