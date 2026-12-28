package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.place.domain.Place

val CardRadius = 30.dp
private const val CARD_PRESSED_SCALE = 0.985f

/** Position d'une fiche, lue seulement au moment de l'appui : la suivre redessinerait à chaque image du défilement. */
class CardBounds {
    var coordinates: LayoutCoordinates? = null

    fun current(): Rect? = coordinates?.takeIf { it.isAttached }?.boundsInRoot()
}

/** Fiche d'un lieu. [isCompact] met la photo à gauche quand la hauteur manque. */
@Composable
fun PlaceCard(place: Place, isCompact: Boolean, onOpen: (Rect?) -> Unit, modifier: Modifier = Modifier) {
    val bounds = remember { CardBounds() }
    val surface = modifier
        .fillMaxWidth()
        .onPlaced { bounds.coordinates = it }
        .pressable(onClick = { onOpen(bounds.current()) }, pressedScale = CARD_PRESSED_SCALE)
        .shadow(10.dp, RoundedCornerShape(CardRadius))
        .background(ColorPair.BODY.background)
    if (isCompact) {
        Row(surface.height(112.dp), verticalAlignment = Alignment.CenterVertically) {
            PhotoOrInitial(place.photo, place.name, place.tone, Modifier.width(112.dp).height(112.dp))
            CardText(place)
        }
    } else {
        Column(surface) {
            PhotoOrInitial(place.photo, place.name, place.tone, Modifier.fillMaxWidth().height(128.dp))
            CardText(place)
        }
    }
}

@Composable
private fun CardText(place: Place) {
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 16.dp)) {
        Text(place.name, style = BeefText.cardTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = place.subtitle(),
            color = ColorPair.SECONDARY.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
        )
        CardProgress(place)
    }
}

@Composable
private fun CardProgress(place: Place) {
    if (place.dishes.isEmpty()) {
        Text(stringResource(R.string.menu_missing), style = BeefText.label, maxLines = 1)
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
