package mg.beef.app.feature.place.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.ProgressBar
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.place.domain.Place

private const val PHOTO_SCROLL_SHARE = 0.55f
private const val TITLE_HEIGHT_SHARE = 0.42f
private val MaxTitleTop = 300.dp
private val PhotoBelowTitle = 130.dp

@Composable
fun PlaceScreen(place: Place, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val tint = rememberPhoto(place.photo)?.tint ?: place.tone
    val windowHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    val titleTop = minOf(MaxTitleTop, windowHeight * TITLE_HEIGHT_SHARE)
    val list = rememberLazyListState()
    val sides = WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)
    Box(modifier.fillMaxSize().background(tint)) {
        PhotoOrInitial(
            path = place.photo,
            name = place.name,
            tone = tint,
            modifier = Modifier
                .fillMaxWidth()
                .height(titleTop + PhotoBelowTitle)
                .graphicsLayer { translationY = -list.scrolledOffset(size.height) * PHOTO_SCROLL_SHARE }
        )
        LazyColumn(
            state = list,
            contentPadding = PaddingValues(
                bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 24.dp
            ),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "title", contentType = "title") { PlaceHeading(place, tint, titleTop, sides) }
            items(place.dishes, key = { it.id }, contentType = { "dish" }) { dish ->
                DishRow(dish, Modifier.background(tint).windowInsetsPadding(sides).padding(horizontal = 20.dp))
            }
        }
        // Les plats ne passent pas sous les boutons du système.
        Spacer(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsBottomHeight(WindowInsets.navigationBars)
                .background(tint)
        )
        PlaceTopBar(place.name, tint, onClose, scrolled = { list.scrolledOffset(titleTop.toPx()) }, titleTop)
    }
}

/** Distance défilée tant que l'en-tête est visible, puis au moins [atLeast] : la suite ne change plus rien. */
fun LazyListState.scrolledOffset(atLeast: Float): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else atLeast * 2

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
                style = BeefText.placeTitle,
                modifier = Modifier.semantics { heading() }
            )
            Text(place.subtitle(), Modifier.padding(top = 8.dp, bottom = 28.dp), color = TintedPage.text)
            if (place.dishes.isEmpty()) {
                Text(stringResource(R.string.menu_missing_reason), color = TintedPage.text, style = BeefText.action)
            } else {
                Text(place.progressSentence(), color = TintedPage.text, style = BeefText.cardTitle)
                ProgressBar(place.tastedShare, TintedPage.text, TintedPage.track, Modifier.padding(top = 12.dp))
            }
        }
    }
}
