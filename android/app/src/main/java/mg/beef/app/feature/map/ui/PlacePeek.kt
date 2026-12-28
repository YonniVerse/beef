package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.core.ui.nameLines
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.choose.ui.PlacePicture
import mg.beef.app.feature.choose.ui.PlaceProgressBar
import mg.beef.app.feature.choose.ui.QuietAction
import mg.beef.app.feature.choose.ui.distanceText
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.CardBounds
import mg.beef.app.feature.place.ui.FavoriteButton
import mg.beef.app.feature.place.ui.subtitle

/** [sameSpotCount] compte les lieux qu'un doigt ne peut pas séparer, celui-ci compris. */
class PeekedPlace(val place: Place, val meters: Double? = null, val sameSpotCount: Int = 1)

class PeekActions(
    val onOpen: (Place, Rect?) -> Unit,
    val onFavorite: (Place) -> Unit,
    val onNext: () -> Unit,
    val onClose: () -> Unit
)

/** Même hauteur avec ou sans photo. En grand texte, l'image laisse sa place aux mots. */
@Composable
internal fun PeekContent(peeked: PeekedPlace, actions: PeekActions, modifier: Modifier = Modifier) {
    val bounds = remember { CardBounds() }
    val place = peeked.place
    Column(modifier.fillMaxWidth().onPlaced { bounds.coordinates = it }) {
        PeekHandle()
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, end = 12.dp, bottom = 12.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).pressable({ actions.onOpen(place, bounds.current()) })
            ) {
                if (!isLargeText()) PlacePicture(place, side = 76.dp)
                PeekText(peeked, Modifier.weight(1f))
            }
            Column {
                RoundButton(R.drawable.ic_close, stringResource(R.string.peek_close), actions.onClose)
                FavoriteButton(place.isFavorite, { actions.onFavorite(place) })
            }
        }
        if (peeked.sameSpotCount > 1) {
            QuietAction(
                text = pluralStringResource(R.plurals.peek_next, peeked.sameSpotCount, peeked.sameSpotCount),
                onClick = actions.onNext,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun PeekHandle() {
    Box(Modifier.fillMaxWidth().height(20.dp), Alignment.Center) {
        Spacer(Modifier.size(40.dp, 5.dp).background(ColorPair.SPOT.foreground, RoundedCornerShape(3.dp)))
    }
}

@Composable
private fun PeekText(peeked: PeekedPlace, modifier: Modifier) {
    val place = peeked.place
    val distance = peeked.meters?.let { distanceText(it) }
    val kind = place.subtitle()
    Column(modifier) {
        Text(place.name, style = BeefText.cardTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            text = if (distance == null) kind else stringResource(R.string.place_kind_and_address, distance, kind),
            color = ColorPair.SECONDARY.foreground,
            maxLines = nameLines(),
            overflow = TextOverflow.Ellipsis
        )
        if (place.countedCount == 0) {
            Text(stringResource(R.string.menu_missing), style = BeefText.label)
            return@Column
        }
        val tasted = place.tastedCount
        Text(pluralStringResource(R.plurals.tasted_short, tasted, tasted, place.countedCount), style = BeefText.label)
        PlaceProgressBar(place, Modifier.padding(top = 6.dp))
    }
}
