package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.meal.domain.MealMode
import mg.beef.app.feature.menu.domain.Dish
import mg.beef.app.feature.place.domain.Place
import mg.beef.app.feature.session.domain.Crew

private const val PHOTO_SCROLL_SHARE = 0.55f
private const val TITLE_HEIGHT_SHARE = 0.3f
private val MaxTitleTop = 240.dp
private val PhotoBelowTitle = 130.dp
private val SpaceAboveButtons = 24.dp

/** Un plat nul en ajoute un. [onPlace] corrige le lieu lui-même. */
class PlaceEdits(val onDish: (Dish?) -> Unit, val onPlace: () -> Unit)

/** Ce qu'on peut faire depuis la page d'un lieu. */
class PlaceActions(
    val onClose: () -> Unit,
    val onRecordMeal: () -> Unit,
    val edits: PlaceEdits,
    val onFavorite: () -> Unit,
    val onStartOrder: (MealMode) -> Unit,
    val onOpenOrder: () -> Unit
)

/** [hasOrder] : une commande de la bande court ici, ou son repas reste à ajouter. */
@Composable
fun PlaceScreen(
    place: Place,
    crew: Crew,
    hasOrder: Boolean,
    actions: PlaceActions,
    modifier: Modifier = Modifier,
    tastes: ForYouViewModel = viewModel(factory = ForYouViewModel.Factory)
) {
    val tint = rememberPhoto(place.photo)?.tint ?: place.tone
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val titleTop = minOf(MaxTitleTop, windowHeight * TITLE_HEIGHT_SHARE)
    val list = rememberLazyListState()
    var buttonsHeight by remember { mutableIntStateOf(0) }
    val sides = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    Box(modifier.fillMaxSize().background(tint)) {
        PlacePhoto(place, tint, list, Modifier.height(titleTop + PhotoBelowTitle))
        PlaceMenu(
            place = place,
            tint = tint,
            list = list,
            edits = actions.edits,
            forYou = rememberForYou(place, crew, tastes),
            bottom = with(LocalDensity.current) { buttonsHeight.toDp() } + SpaceAboveButtons,
            heading = { PlaceHeading(place, tint, titleTop, sides) },
            footer = { PlaceDetails(place, crew, actions.edits.onPlace, it) }
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .onSizeChanged { buttonsHeight = it.height }
                .fillMaxWidth()
                .background(tint)
                .windowInsetsPadding(sides)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            PlaceButtons(place, hasOrder, actions)
        }
        PlaceTopBar(place, tint, actions, scrolled = { list.scrolledOffset(titleTop.toPx()) }, titleTop)
    }
}

@Composable
private fun PlacePhoto(place: Place, tint: Color, list: LazyListState, modifier: Modifier) {
    // La vignette, déjà là, attend la grande.
    val isLargeReady = rememberPhoto(place.largePhoto) != null
    PhotoOrInitial(
        path = if (isLargeReady) place.largePhoto else place.photo,
        name = place.name,
        tone = tint,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { translationY = -list.scrolledOffset(size.height) * PHOTO_SCROLL_SHARE }
    )
}

/** Distance défilée tant que l'en-tête est visible, puis au moins [atLeast] : la suite ne change plus rien. */
fun LazyListState.scrolledOffset(atLeast: Float): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else atLeast * 2

/** Le nom, puis tout de suite où en est la bande : le but est de goûter toute la carte. */
@Composable
private fun PlaceHeading(place: Place, tint: Color, titleTop: Dp, sides: WindowInsets) {
    Column {
        Spacer(Modifier.height(titleTop))
        Column(
            Modifier
                .fillMaxWidth()
                .photoScrim(tint)
                .windowInsetsPadding(sides)
                .padding(horizontal = 20.dp)
                .padding(bottom = 14.dp)
        ) {
            Text(
                text = place.name,
                color = TintedPage.text,
                style = BeefText.screenTitle,
                modifier = Modifier.semantics { heading() }
            )
            Text(place.subtitle(), Modifier.padding(top = 8.dp), color = TintedPage.text)
            place.originSentence()?.let { Text(it, Modifier.padding(top = 4.dp), color = TintedPage.text) }
            Spacer(Modifier.height(18.dp))
            if (place.dishes.isEmpty()) {
                Text(stringResource(R.string.menu_missing_reason), color = TintedPage.text, style = BeefText.action)
            } else {
                Text(place.progressSentence(), color = TintedPage.text, style = BeefText.cardTitle)
                ProgressBar(place.tastedShare, TintedPage.text, TintedPage.track, Modifier.padding(top = 12.dp))
            }
        }
    }
}

/** Après les plats : qui a envie d'y aller, comment appeler, quand venir. */
@Composable
private fun PlaceDetails(place: Place, crew: Crew, onEdit: () -> Unit, modifier: Modifier) {
    Column(modifier.padding(top = 28.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(place.fansSentence(crew), color = TintedPage.text)
        PlaceFacts(place)
        PlaceHabits(place.usual)
        if (place.origin.canBeCorrected && !place.isHidden) {
            TextLink(stringResource(R.string.place_edit_title), onEdit, color = TintedPage.text)
        }
    }
}
