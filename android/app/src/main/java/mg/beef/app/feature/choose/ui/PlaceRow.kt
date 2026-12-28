package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.initialOf
import mg.beef.app.core.ui.nameLines
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.subtitle
import mg.beef.app.feature.place.ui.tone

private const val METERS_PER_STEP = 10
private const val METERS_PER_KILOMETER = 1000.0
private val RowShape = RoundedCornerShape(18.dp)
private val PictureShape = RoundedCornerShape(16.dp)

/**
 * Ligne d'une liste de lieux. [detail] remplace l'adresse quand il dit pourquoi le lieu est là. [hasProgress] montre où
 * en est sa carte.
 */
@Composable
fun PlaceRow(
    place: Place,
    here: GeoPoint?,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    hasProgress: Boolean = false
) {
    val surface = modifier.clip(RowShape).clickable(role = Role.Button, onClick = onOpen)
    PlaceLine(place, here, surface, detail, hasProgress)
}

/** La même ligne, à cocher. */
@Composable
fun PlaceCheckRow(place: Place, here: GeoPoint?, isChecked: Boolean, onToggle: () -> Unit) {
    val toggle = Modifier.clip(RowShape).toggleable(isChecked, role = Role.Checkbox, onValueChange = { onToggle() })
    PlaceLine(place, here, toggle, detail = null) { CheckBox(isChecked) }
}

@Composable
private fun PlaceLine(
    place: Place,
    here: GeoPoint?,
    modifier: Modifier,
    detail: String?,
    hasProgress: Boolean = false,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().heightIn(min = 68.dp).padding(vertical = 8.dp)
    ) {
        PlacePicture(place)
        Column(Modifier.weight(1f)) {
            Text(place.name, style = BeefText.action, maxLines = nameLines(), overflow = TextOverflow.Ellipsis)
            Text(
                text = detail ?: place.subtitle(),
                color = ColorPair.SECONDARY.foreground,
                maxLines = nameLines(),
                overflow = TextOverflow.Ellipsis
            )
            if (hasProgress) PlaceProgressBar(place, Modifier.padding(top = 6.dp))
        }
        here?.let { Text(distanceText(it.metersTo(place.position)), color = ColorPair.SECONDARY.foreground) }
        trailing()
    }
}

@Composable
fun PlaceProgressBar(place: Place, modifier: Modifier = Modifier) =
    ProgressBar(place.tastedShare, ColorPair.PROGRESS.foreground, ColorPair.PROGRESS.background, modifier)

@Composable
fun PlacePicture(place: Place, modifier: Modifier = Modifier, side: Dp = 52.dp) {
    val shape = modifier.size(side).clip(PictureShape)
    if (place.photo != null) {
        PhotoOrInitial(place.photo, place.name, place.tone, shape, PhotoSize.THUMBNAIL)
        return
    }
    Box(shape.background(place.tone).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Text(initialOf(place.name), color = TintedPage.text, style = BeefText.cardTitle)
    }
}

@Composable
private fun CheckBox(isChecked: Boolean) {
    val colors = if (isChecked) ColorPair.SELECTED else ColorPair.FIELD
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(32.dp).background(colors.background, RoundedCornerShape(11.dp))
    ) {
        if (isChecked) Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.foreground)
    }
}

/** « 250 m », puis « 1,2 km » : au-delà du kilomètre, le mètre n'aide plus à choisir. */
@Composable
fun distanceText(meters: Double): String = if (meters < METERS_PER_KILOMETER) {
    stringResource(R.string.distance_meters, (meters / METERS_PER_STEP).toInt() * METERS_PER_STEP)
} else {
    stringResource(R.string.distance_kilometers, meters / METERS_PER_KILOMETER)
}
