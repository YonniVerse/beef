package mg.beef.app.feature.place.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.PlaceType

@get:StringRes
val PlaceType.label: Int
    get() = when (this) {
        PlaceType.RESTAURANT -> R.string.type_restaurant
        PlaceType.FAST_FOOD -> R.string.type_fast_food
        PlaceType.CAFE -> R.string.type_cafe
        PlaceType.BAR -> R.string.type_bar
        PlaceType.STREET_FOOD -> R.string.type_street_food
    }

val Place.tone: Color
    get() = when (type) {
        PlaceType.RESTAURANT -> PlaceTones.restaurant
        PlaceType.FAST_FOOD -> PlaceTones.fastFood
        PlaceType.CAFE -> PlaceTones.cafe
        PlaceType.BAR -> PlaceTones.bar
        PlaceType.STREET_FOOD -> PlaceTones.streetFood
    }

/** « Pizzeria, 85 rue Colbert », ou le type seul si l'adresse manque. Un lieu fermé le dit d'abord. */
@Composable
fun Place.subtitle(): String {
    val type = stringResource(if (servesPizza) R.string.type_pizzeria else type.label)
    val kind = if (isClosed) stringResource(R.string.place_closed, type) else type
    return address?.let { stringResource(R.string.place_kind_and_address, kind, it) } ?: kind
}

/** D'où vient le lieu. Un lieu importé et pas encore vérifié ne dit rien. */
@Composable
fun Place.originSentence(): String? = when {
    isHidden -> R.string.place_hidden
    origin.isPending -> R.string.place_pending
    origin.isVerified -> R.string.place_verified
    origin.isFromCommunity -> R.string.place_from_community
    else -> null
}?.let { stringResource(it) }

@Composable
fun Place.progressSentence(): String = if (isFullyTasted) {
    stringResource(R.string.menu_fully_tasted)
} else {
    pluralStringResource(R.plurals.tasted_dishes, tastedCount, tastedCount, countedCount)
}
