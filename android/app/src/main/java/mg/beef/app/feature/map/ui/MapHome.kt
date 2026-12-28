package mg.beef.app.feature.map.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import mg.beef.app.R
import mg.beef.app.core.ui.PanelStop
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.core.ui.windowSize
import mg.beef.app.feature.addplace.data.canLocate
import mg.beef.app.feature.choose.ui.Here

/** Le zoom, « Revenir à moi » et leurs marges. */
private val ZoomRoom = 180.dp

/** Tout ce qui se pose sur le plan de l'accueil. */
@Composable
fun MapHome(
    content: MapContent,
    sheets: MapSheets,
    camera: MapCamera,
    actions: MapActions,
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val isWide = isWideWindow()
    val returnToMe = rememberReturnToMe(content.choose.here, camera, actions.location.onAnswer)
    val parts = MapParts(
        top = { placed ->
            MapTop(content.crew, content.status.unreadCount, actions.top, placed) {
                MapSearch(sheets.search, sheets.searchTouches, it)
            }
        },
        sheet = { HomeSheet(content, sheets, actions) },
        tools = { MapTools(camera, returnToMe, it, hasZoom = sheets.cover.hasRoomForZoom()) },
        note = { HomeNote(content, it) },
        dock = dock
    )
    LinkSearchToPanel(content, sheets, actions, isWide)
    Box(modifier.fillMaxSize()) {
        StatusBarVeil()
        if (isWide) {
            WideMapControls(sheets, parts)
        } else {
            TallMapControls(sheets, isPeeking = content.places.selected != null, parts)
        }
    }
}

/** Le panneau des lieux et, posée dessus, la fiche du lieu touché. */
@Composable
private fun BoxScope.HomeSheet(content: MapContent, sheets: MapSheets, actions: MapActions) {
    val uiState = content.places
    if (uiState.places.isEmpty()) {
        if (uiState.isLoaded) {
            MapPanel(Modifier.align(Alignment.BottomCenter).onSizeChanged { sheets.noticeHeight = it.height }) {
                Text(stringResource(R.string.places_waiting))
            }
        }
        return
    }
    val here = content.choose.point
    val selected = uiState.selected
    val typed = sheets.search.text.toString()
    PlacesPanel(
        state = sheets.panel,
        content = PlacesPanelContent(uiState.places, content.crew, here, typed, content.choose.filter),
        actions = actions.panel,
        // Couvert par la fiche, il ne doit plus être lu par TalkBack.
        modifier = if (selected == null) Modifier else Modifier.clearAndSetSemantics { }
    )
    PlacePeek(
        peeked = selected?.let { PeekedPlace(it, here?.metersTo(it.position), sheets.countAround(it.id)) },
        actions = PeekActions(
            onOpen = actions.onOpen,
            onFavorite = actions.onFavorite,
            onNext = { selected?.let { actions.onSelect(sheets.after(it.id)) } },
            onClose = { actions.onSelect(null) }
        ),
        // Assez haute pour couvrir le résumé du panneau, même en grand texte.
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .heightIn(min = with(LocalDensity.current) { sheets.panel.summaryHeight.toDp() }),
        state = sheets.peek
    )
}

/** Chercher ouvre le panneau en entier, et le quitter vide la recherche. Une fiche ouverte replie le panneau. */
@Composable
private fun LinkSearchToPanel(content: MapContent, sheets: MapSheets, actions: MapActions, isWide: Boolean) {
    val panel = sheets.panel
    val isTyping by sheets.searchTouches.collectIsFocusedAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val hasPlaces = content.places.places.isNotEmpty()
    LaunchedEffect(content.places.selected?.id) {
        if (content.places.selected != null) panel.goTo(PanelStop.SUMMARY)
    }
    LaunchedEffect(isTyping, hasPlaces, isWide) {
        if (!isTyping || !hasPlaces) return@LaunchedEffect
        actions.onSelect(null)
        if (isWide) return@LaunchedEffect
        // Des lieux tout juste arrivés : le panneau n'est pas encore mesuré.
        snapshotFlow { panel.isReady }.first { it }
        try {
            panel.goTo(PanelStop.FULL)
        } finally {
            // Le doigt a repris le panneau en route : le clavier n'a plus de liste à filtrer.
            if (panel.stop != PanelStop.FULL) focusManager.clearFocus()
        }
    }
    LaunchedEffect(panel.stop, isWide) {
        if (isWide || panel.stop == PanelStop.FULL) return@LaunchedEffect
        focusManager.clearFocus()
        sheets.search.clearText()
    }
    LaunchedEffect(isTyping || panel.stop != PanelStop.SUMMARY) {
        if ((isTyping || panel.stop != PanelStop.SUMMARY) && context.canLocate()) actions.location.onListOpened()
    }
    BackHandler(isWide && sheets.search.text.isNotEmpty()) {
        focusManager.clearFocus()
        sheets.search.clearText()
    }
}

/** Sans la place, deux doigts agrandissent encore le plan : « Revenir à moi » reste seul. */
@Composable
@ReadOnlyComposable
private fun MapCover.hasRoomForZoom(): Boolean =
    with(LocalDensity.current) { windowSize().height - (top + bottom).toDp() } >= ZoomRoom

@Composable
private fun HomeNote(content: MapContent, modifier: Modifier) {
    when {
        content.status.isOffline -> MapNote(stringResource(R.string.crew_offline), modifier)
        content.choose.here is Here.Searching -> MapNote(stringResource(R.string.around_searching), modifier)
    }
}
