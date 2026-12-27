package mg.beef.app.feature.map.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.feature.map.domain.DistrictState
import mg.beef.app.feature.map.domain.GeoPoint

private const val COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

@Composable
fun MapRoute(viewModel: MapViewModel = viewModel(factory = MapViewModel.Factory)) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MapScreen(uiState, viewModel::onMapTouched)
}

@Composable
fun MapScreen(uiState: MapUiState, onMapTouch: (GeoPoint) -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(R.string.map_description)
    Column(modifier.fillMaxSize()) {
        DistrictMap(
            uiState = uiState,
            onMapTouch = onMapTouch,
            modifier = Modifier.weight(1f).fillMaxWidth().semantics { contentDescription = description }
        )
        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.onSurface)
        Surface(Modifier.fillMaxWidth()) {
            Column(Modifier.navigationBarsPadding().padding(top = 16.dp)) {
                DistrictSummary(uiState, Modifier.padding(horizontal = 16.dp))
                Attribution()
            }
        }
    }
}

@Composable
private fun DistrictSummary(uiState: MapUiState, modifier: Modifier = Modifier) {
    val district = uiState.lastTouch?.district
    // Deux lignes réservées dès le départ : la carte ne change pas de taille au premier appui.
    Column(modifier.heightIn(min = 52.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        if (district == null) {
            Text(stringResource(R.string.map_hint), style = MaterialTheme.typography.bodyLarge)
        } else {
            Text(district.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stringResource(uiState.stateOf(district).label), style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
private fun Attribution() {
    val uriHandler = LocalUriHandler.current
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.map_attribution_action)) {
                uriHandler.openUri(COPYRIGHT_URL)
            }
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp)
    ) {
        Text(stringResource(R.string.map_attribution), style = MaterialTheme.typography.bodySmall)
    }
}

private val DistrictState.label: Int
    get() = when (this) {
        DistrictState.EMPTY -> R.string.district_empty
        DistrictState.DELIVERY -> R.string.district_delivery
        DistrictState.ON_SITE -> R.string.district_on_site
    }
