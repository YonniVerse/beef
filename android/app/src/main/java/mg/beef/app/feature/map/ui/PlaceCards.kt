package mg.beef.app.feature.map.ui

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.feature.map.domain.CardFollow
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.place.ui.PlaceCard
import mg.beef.app.feature.session.domain.Crew

private val MaxCardWidth = 380.dp

/** En paysage, une fiche garde une largeur lisible et laisse voir le plan à côté. */
private object CardWidth : PageSize {
    override fun Density.calculateMainAxisPageSize(availableSpace: Int, pageSpacing: Int) =
        minOf(availableSpace, MaxCardWidth.roundToPx())
}

@Composable
fun PlaceCards(
    pager: PagerState,
    places: List<Place>,
    crew: Crew,
    isCompact: Boolean,
    onOpen: (Place, Rect?) -> Unit,
    onFavorite: (Place) -> Unit,
    modifier: Modifier = Modifier
) {
    // Les fiches sans photo sont plus basses : la zone garde la hauteur de la plus grande, sinon le plan sauterait.
    var tallest by remember { mutableIntStateOf(0) }
    val minHeight = with(LocalDensity.current) { tallest.toDp() }
    HorizontalPager(
        state = pager,
        verticalAlignment = Alignment.Bottom,
        pageSize = CardWidth,
        snapPosition = SnapPosition.Start,
        contentPadding = PaddingValues(start = 33.dp, end = 33.dp, top = 8.dp, bottom = 16.dp),
        pageSpacing = 10.dp,
        beyondViewportPageCount = 1,
        key = { places[it].id },
        modifier = modifier.heightIn(min = minHeight).onSizeChanged { tallest = maxOf(tallest, it.height) }
    ) { page ->
        val place = places[page]
        PlaceCard(place, crew, isCompact, onOpen = { onOpen(place, it) }, onFavorite = { onFavorite(place) })
    }
}

private val PagerState.position: Float get() = currentPage + currentPageOffsetFraction

/** Relie les fiches et le plan : le plan suit chaque image du défilement, et un lieu demandé amène sa fiche. */
@Composable
fun LinkCardsToMap(
    pager: PagerState,
    camera: MapCamera,
    places: List<Place>,
    focusedId: String?,
    onSelect: (String) -> Unit,
    onFocused: () -> Unit
) {
    var isFocusing by remember { mutableStateOf(false) }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentOnFocused by rememberUpdatedState(onFocused)

    LaunchedEffect(pager, camera, places) {
        val follow = CardFollow(places.map { it.position })
        var isFollowing = false
        snapshotFlow { pager.position.takeIf { pager.isScrollInProgress && !isFocusing } }.collect { position ->
            if (position != null && !isFollowing) camera.center?.let { follow.grab(position, it) }
            // À l'arrêt, une dernière mise en place : la fin du défilement peut tomber entre deux images.
            if (position != null || isFollowing) camera.jumpTo(follow.centerAt(position ?: pager.position))
            isFollowing = position != null
        }
    }
    LaunchedEffect(pager, places) {
        snapshotFlow { pager.currentPage.takeIf { !isFocusing } }.collect { page ->
            if (page != null) places.getOrNull(page)?.let { currentOnSelect(it.id) }
        }
    }
    LaunchedEffect(focusedId, places, camera.map) {
        val page = places.indexOfFirst { it.id == focusedId }
        if (page < 0 || camera.map == null) return@LaunchedEffect
        isFocusing = true
        currentOnSelect(places[page].id)
        try {
            camera.glideTo(places[page].position)
            if (BeefMotion.isAllowed()) {
                pager.animateScrollToPage(page, animationSpec = BeefMotion.surface())
            } else {
                pager.scrollToPage(page)
            }
        } finally {
            isFocusing = false
        }
        currentOnFocused()
    }
}
