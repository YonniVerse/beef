package mg.beef.app.feature.meal.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.domain.toSearchText
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.feature.place.domain.GeoPoint
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.domain.Spot

private const val SEARCH_LENGTH = 60
private const val METERS_PER_STEP = 10

private class Candidate(val id: String, val name: String, val meters: Int?, val searchText: String)

/** [onAdd] reçoit le nom cherché quand aucun lieu ne le porte, sinon un texte vide. */
@Composable
fun PlacePicker(
    places: List<Place>,
    here: GeoPoint?,
    onClose: () -> Unit,
    onAdd: (String) -> Unit,
    onPick: (String) -> Unit
) {
    val candidates = remember(places, here) {
        places.filterNot { it.isHidden }
            .map { Candidate(it.id, it.name, it.position.roundedMetersTo(here), it.name.toSearchText()) }
            .nearestFirst()
    }
    NearbyPicker(stringResource(R.string.pick_place_title), candidates, onClose, onPick) { unknownName ->
        val label = when (unknownName) {
            null -> stringResource(R.string.add_place_title)
            else -> stringResource(R.string.add_place_named, unknownName)
        }
        BeefButton(label, { onAdd(unknownName.orEmpty()) }, style = ButtonStyle.QUIET)
    }
}

/** Le téléphone cherche lui-même l'endroit le plus proche : seule la réponse choisie sera envoyée. */
@Composable
fun SpotPicker(spots: List<Spot>, here: GeoPoint?, onClose: () -> Unit, onPick: (String) -> Unit) {
    val candidates = remember(spots, here) {
        spots.map {
            val names = (it.aliases + it.name).joinToString(" ").toSearchText()
            Candidate(it.id, it.name, it.position.roundedMetersTo(here), names)
        }.nearestFirst()
    }
    NearbyPicker(stringResource(R.string.extras_spot_label), candidates, onClose, onPick)
}

private fun GeoPoint.roundedMetersTo(here: GeoPoint?): Int? =
    here?.let { (metersTo(it) / METERS_PER_STEP).toInt() * METERS_PER_STEP }

private fun List<Candidate>.nearestFirst() = sortedWith(compareBy({ it.meters }, { it.searchText }))

/** [action] se pose en bas. Elle reçoit le nom tapé si personne ne le porte. */
@Composable
private fun NearbyPicker(
    title: String,
    candidates: List<Candidate>,
    onClose: () -> Unit,
    onPick: (String) -> Unit,
    action: @Composable (unknownName: String?) -> Unit = { }
) {
    val search = rememberTextFieldState()
    val typed = search.text.toString().trim()
    val found = remember(candidates, typed) {
        val query = typed.toSearchText()
        candidates.filter { query in it.searchText }
    }
    val unknownName = typed.takeIf { it.isNotEmpty() && found.isEmpty() }
    PageFrame(title, onClose, action = { action(unknownName) }) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BeefField(
                state = search,
                label = stringResource(R.string.pick_search_label),
                maxLength = SEARCH_LENGTH,
                onSubmit = { },
                modifier = Modifier.padding(horizontal = 20.dp),
                isSearch = true
            )
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {
                if (unknownName != null) {
                    item(key = "none", contentType = "none") { NoneNamed(unknownName) }
                }
                items(found, key = { it.id }, contentType = { "candidate" }) { candidate ->
                    CandidateRow(candidate) { onPick(candidate.id) }
                }
            }
        }
    }
}

@Composable
private fun NoneNamed(name: String) = Text(
    text = stringResource(R.string.pick_none, name),
    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    style = BeefText.action
)

@Composable
private fun CandidateRow(candidate: Candidate, onPick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onPick)
            .heightIn(min = 60.dp)
            .padding(vertical = 8.dp)
    ) {
        Text(candidate.name, style = BeefText.action)
        candidate.meters?.let {
            Text(stringResource(R.string.pick_distance, it), color = ColorPair.SECONDARY.foreground)
        }
    }
}
