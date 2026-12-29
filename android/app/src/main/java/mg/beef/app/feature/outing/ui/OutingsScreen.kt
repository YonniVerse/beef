package mg.beef.app.feature.outing.ui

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import mg.beef.app.R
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
    dock: @Composable () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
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
            if (tab == 0) {
                val calendar = remember(uiState) { Calendar(uiState.meals, uiState.outings) }
                val actions = CalendarActions(
                    onOpenMeal = exits.onOpenMeal,
                    onOpenOuting = exits.onOpenOuting,
                    onPlan = { day -> exits.onPlan { plannedDay = day } }
                )
                CalendarScreen(calendar, places, LocalDate.now(), actions, Modifier.weight(1f))
            } else {
                AlbumScreen(album, opening, Modifier.weight(1f))
            }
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
