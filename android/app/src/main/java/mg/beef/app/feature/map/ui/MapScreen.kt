package mg.beef.app.feature.map.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlacesUiState
import mg.beef.app.feature.session.domain.Crew

private val CompactHeight = 520.dp

class MapActions(
    val onSelect: (String) -> Unit,
    val onFocus: (String) -> Unit,
    val onFocused: () -> Unit,
    val onOpen: (Place, Rect?) -> Unit,
    val onFavorite: (Place) -> Unit,
    val top: TopActions
)

class TopActions(
    val onOpenCrew: () -> Unit,
    val onOpenNotifications: () -> Unit,
    val onSearch: () -> Unit,
    val onAdd: () -> Unit
)

/** [dock] est la barre du bas, commune aux onglets : sa hauteur compte dans la zone cachée du plan. */
@Composable
fun MapScreen(
    crew: Crew,
    uiState: PlacesUiState,
    unreadCount: Int,
    actions: MapActions,
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val camera = remember { MapCamera() }
    var topHeight by remember { mutableIntStateOf(0) }
    var bottomHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(camera.map, topHeight, bottomHeight) { camera.keepClear(topHeight, bottomHeight) }

    Box(modifier.fillMaxSize()) {
        PlaceMap(camera, uiState, actions.onFocus, Modifier.fillMaxSize())
        TopControls(crew, unreadCount, actions.top, Modifier.onSizeChanged { topHeight = it.height })
        Column(Modifier.align(Alignment.BottomCenter).onSizeChanged { bottomHeight = it.height }) {
            MapAttribution(Modifier.padding(start = 16.dp))
            if (uiState.places.isNotEmpty()) LinkedCards(camera, crew, uiState, actions)
            if (uiState.isLoaded && uiState.places.isEmpty()) MapPanel { Text(stringResource(R.string.places_waiting)) }
            dock()
        }
    }
}

@Composable
private fun LinkedCards(camera: MapCamera, crew: Crew, uiState: PlacesUiState, actions: MapActions) {
    val places = uiState.places
    val pager = rememberPagerState { places.size }
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    LinkCardsToMap(pager, camera, places, uiState.focusedId, actions.onSelect, actions.onFocused)
    PlaceCards(pager, places, crew, isCompact = windowHeight < CompactHeight, actions.onOpen, actions.onFavorite)
}

/** La bande et les notifications au-dessus ; la recherche et l'ajout dessous, où le champ a sa largeur. */
@Composable
fun TopControls(crew: Crew, unreadCount: Int, actions: TopActions, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        CrewChips(crew, unreadCount, actions.onOpenCrew, actions.onOpenNotifications)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            SearchChip(actions.onSearch, Modifier.weight(1f))
            RoundButton(R.drawable.ic_add, stringResource(R.string.add_place_title), actions.onAdd)
        }
    }
}

/** Ressemble à un champ, mais ouvre la page où l'on tape. */
@Composable
private fun SearchChip(onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pressable(onOpen)
            .shadow(6.dp, RoundedCornerShape(24.dp))
            .background(ColorPair.BODY.background)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp)
    ) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = ColorPair.BODY.foreground)
        Text(stringResource(R.string.search_action), style = BeefText.label)
    }
}
