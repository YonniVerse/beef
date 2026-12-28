package mg.beef.app.feature.choose.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Segments
import mg.beef.app.feature.addplace.data.canLocate
import mg.beef.app.feature.addplace.ui.rememberLocationRequest
import mg.beef.app.feature.addplace.ui.rememberLocationRetry
import mg.beef.app.feature.choose.domain.Radius
import mg.beef.app.feature.choose.domain.around
import mg.beef.app.feature.map.ui.MapCamera
import mg.beef.app.feature.place.domain.CityArea
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place

/** [startsPicking] : ouverte seulement pour choisir un point, elle se ferme une fois le point choisi. */
@Composable
fun AroundPage(
    places: List<Place>,
    viewModel: ChooseViewModel,
    uiState: ChooseUiState,
    startsPicking: Boolean,
    onClose: () -> Unit,
    onOpenPlace: (String) -> Unit
) {
    val camera = remember { MapCamera() }
    var isPicking by rememberSaveable { mutableStateOf(startsPicking) }
    val radius = uiState.request.radius
    val point = uiState.point
    val near = remember(places, point, radius) { point?.let { places.around(it, radius) }.orEmpty() }
    if (!startsPicking) LocateOnOpening(viewModel, uiState.here)
    val confirm = {
        viewModel.pick(camera.center ?: point ?: CityArea.center)
        isPicking = false
        if (startsPicking) onClose()
    }
    PageFrame(stringResource(R.string.around_title), onClose, action = {
        when {
            isPicking -> BeefButton(stringResource(R.string.around_confirm_point), confirm)
            point == null -> PositionActions(uiState.here, viewModel, onPick = { isPicking = true })
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AroundMap(camera, AroundMapLook(point, radius, isPicking), near.map { it.place })
            if (isPicking || point == null) {
                PositionSentence(uiState.here, isPicking)
            } else {
                Segments(
                    labels = Radius.entries.map { stringResource(it.label) },
                    selected = radius.ordinal,
                    onSelect = { viewModel.ask(uiState.request.copy(radius = Radius.entries[it])) },
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                NearbyList(near.map { it.place }, point, radius, onPick = { isPicking = true }, onOpenPlace)
            }
        }
    }
}

@Composable
private fun LocateOnOpening(viewModel: ChooseViewModel, here: Here) {
    val context = LocalContext.current
    val ask = rememberLocationRequest { isAllowed ->
        if (isAllowed) viewModel.locateIfUnknown() else viewModel.onLocationRefused()
    }
    var hasAsked by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!hasAsked && here is Here.Unknown) ask()
        hasAsked = true
    }
    // L'accès a pu être donné dans les réglages du téléphone.
    LifecycleResumeEffect(here) {
        if (here is Here.Refused && context.canLocate()) viewModel.locate()
        onPauseOrDispose { }
    }
}

@Composable
private fun PositionActions(here: Here, viewModel: ChooseViewModel, onPick: () -> Unit) {
    val retry = rememberLocationRetry { isAllowed ->
        if (isAllowed) viewModel.locate() else viewModel.onLocationRefused()
    }
    BeefButton(stringResource(R.string.around_pick_point), onPick)
    val label = if (here is Here.Refused) R.string.around_allow else R.string.around_retry
    if (here !is Here.Searching) BeefButton(stringResource(label), retry, style = ButtonStyle.QUIET)
}

@Composable
private fun PositionSentence(here: Here, isPicking: Boolean) {
    val sentence = when {
        isPicking -> R.string.around_move_map
        here is Here.Refused -> R.string.around_refused
        here is Here.NotFound -> R.string.around_not_found
        here is Here.OutOfCity -> R.string.around_out_of_city
        else -> R.string.around_searching
    }
    Text(
        text = stringResource(sentence),
        modifier = Modifier.padding(horizontal = 20.dp).semantics { liveRegion = LiveRegionMode.Polite },
        style = BeefText.action
    )
}

@Composable
private fun NearbyList(
    near: List<Place>,
    here: GeoPoint,
    radius: Radius,
    onPick: () -> Unit,
    onOpenPlace: (String) -> Unit
) {
    LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp), modifier = Modifier.fillMaxWidth()) {
        item(key = "count") {
            SectionTitle(near.size.placesWithin(radius), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (near.isEmpty()) {
            item(key = "none") { Text(stringResource(R.string.around_none), color = ColorPair.SECONDARY.foreground) }
        }
        items(near, key = { it.id }) { place -> PlaceRow(place, here, onOpen = { onOpenPlace(place.id) }) }
        item(key = "pick") {
            Box(Modifier.padding(top = 14.dp)) {
                BeefButton(stringResource(R.string.around_pick_point), onPick, style = ButtonStyle.QUIET)
            }
        }
    }
}

@Composable
private fun Int.placesWithin(radius: Radius): String = if (radius == Radius.CITY) {
    stringResource(R.string.around_count_city, placeCount(this))
} else {
    stringResource(R.string.around_count, placeCount(this), stringResource(radius.label))
}
