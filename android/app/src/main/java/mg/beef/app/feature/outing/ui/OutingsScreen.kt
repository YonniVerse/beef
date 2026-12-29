package mg.beef.app.feature.outing.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.SegmentStyle
import mg.beef.app.core.ui.Segments
import mg.beef.app.core.ui.isWideWindow
import mg.beef.app.feature.album.ui.AlbumOverlay
import mg.beef.app.feature.album.ui.AlbumScreen
import mg.beef.app.feature.album.ui.AlbumViewModel
import mg.beef.app.feature.album.ui.rememberPhotoOpening
import mg.beef.app.feature.map.ui.CrewChips
import mg.beef.app.feature.map.ui.CrewStatus
import mg.beef.app.feature.outing.domain.Calendar
import mg.beef.app.feature.outing.domain.OutingMoment
import mg.beef.app.feature.outing.domain.PlanStart
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

/** Le calendrier et l'album. [isOnTop] : aucune page ne couvre cet écran. */
@Composable
fun OutingsScreen(
    crew: Crew,
    status: CrewStatus,
    places: List<Place>,
    viewModel: OutingsViewModel,
    album: AlbumViewModel,
    exits: OutingsExits,
    isOnTop: Boolean,
    dock: @Composable () -> Unit,
    albumRequest: AlbumRequest = rememberAlbumRequest()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    OnAlbumAsked(albumRequest) { tab = 1 }
    var plannedDay by rememberSaveable { mutableStateOf<LocalDate?>(null) }
    val opening = rememberPhotoOpening()
    Box(Modifier.fillMaxSize().background(ColorPair.BODY.background)) {
        // Sous une photo ouverte, TalkBack ne doit lire que la photo.
        Column(if (opening.isOpen) Modifier.clearAndSetSemantics { } else Modifier) {
            OutingsHeader(
                chips = { CrewChips(crew, status, exits.onOpenCrew, exits.onOpenNotifications) },
                tab = tab,
                onSelect = { tab = it }
            )
            val calendar = remember(uiState) { Calendar(uiState.meals, uiState.outings) }
            val actions = CalendarActions(
                onOpenMeal = exits.onOpenMeal,
                onOpenOuting = exits.onOpenOuting,
                onPlan = { day -> exits.onPlan { plannedDay = day } }
            )
            TabPages(
                tab = tab,
                modifier = Modifier.weight(1f),
                calendar = { page -> CalendarScreen(calendar, places, LocalDate.now(), actions, page) },
                album = { page -> AlbumScreen(album, opening, page) }
            )
            dock()
        }
        AlbumOverlay(album, crew, opening, isOnTop)
    }
    plannedDay?.let { day ->
        PlanOutingSheet(PlanStart(OutingMoment(day)), places, uiState.meals, { plannedDay = null }) { at, placeId ->
            viewModel.propose(at, placeId)
            plannedDay = null
            exits.onProposed()
        }
    }
}

@Composable
private fun OnAlbumAsked(request: AlbumRequest, onOpen: () -> Unit) = LaunchedEffect(request.isAsked) {
    if (!request.isAsked) return@LaunchedEffect
    onOpen()
    request.onShown()
}

/** Les deux pages gardent leur position. L'album n'est chargé qu'à sa première visite. */
@Composable
private fun TabPages(
    tab: Int,
    modifier: Modifier = Modifier,
    calendar: @Composable (Modifier) -> Unit,
    album: @Composable (Modifier) -> Unit
) {
    var isAlbumVisited by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(tab) { if (tab == 1) isAlbumVisited = true }
    Box(modifier) {
        calendar(Modifier.tabPage(tab == 0, startsShown = tab == 0))
        if (isAlbumVisited) album(Modifier.tabPage(tab == 1, startsShown = false))
    }
}

@Composable
private fun Modifier.tabPage(isVisible: Boolean, startsShown: Boolean): Modifier {
    // L'album arrive après l'ouverture de l'écran : il doit partir de zéro pour apparaître en fondu.
    val alpha = remember { Animatable(if (startsShown) 1f else 0f) }
    LaunchedEffect(isVisible) { alpha.animateTo(if (isVisible) 1f else 0f, BeefMotion.fade()) }
    return this
        .fillMaxSize()
        .graphicsLayer { this.alpha = alpha.value }
        .zIndex(if (isVisible) 1f else 0f)
        .then(if (isVisible) Modifier else Modifier.hiddenTab())
}

private fun Modifier.hiddenTab(): Modifier = clearAndSetSemantics { hideFromAccessibility() }
    .focusProperties { canFocus = false }
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    }

@Composable
fun OutingsHeader(chips: @Composable () -> Unit, tab: Int, onSelect: (Int) -> Unit) {
    val placed = Modifier
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
        .padding(horizontal = 16.dp)
    val labels = listOf(stringResource(R.string.calendar_tab), stringResource(R.string.album_tab))
    if (isWideWindow()) {
        Row(placed.padding(vertical = 6.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { chips() }
            Segments(labels, tab, onSelect, Modifier.weight(1f), SegmentStyle.TABS)
        }
    } else {
        Column(placed.padding(top = 14.dp, bottom = 10.dp), Arrangement.spacedBy(12.dp)) {
            chips()
            Segments(labels, tab, onSelect, style = SegmentStyle.TABS)
        }
    }
}
