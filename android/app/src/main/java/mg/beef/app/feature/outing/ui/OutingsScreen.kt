package mg.beef.app.feature.outing.ui

import android.animation.ValueAnimator
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.LightSystemIcons
import mg.beef.app.core.ui.PlaceTones
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.core.ui.washOf
import mg.beef.app.feature.outing.domain.Outing
import mg.beef.app.feature.session.domain.Crew

private const val SIDE_TILT = 2.5f
private const val SIDE_SHRINK = 0.06f

/** Grandes photos des sorties. Le fond passe d'une teinte à l'autre au rythme du doigt. */
@Composable
fun OutingsScreen(
    outings: List<Outing>,
    crew: Crew,
    onOpenPlace: (String, Rect?) -> Unit,
    dock: @Composable () -> Unit,
    modifier: Modifier = Modifier
) {
    val pager = rememberPagerState { outings.size }
    val tints = outings.map { rememberPhoto(it.photo)?.tint ?: PlaceTones.restaurant }
    LightSystemIcons()
    Column(modifier.fillMaxSize().drawBehind { drawRect(washOf(pager.blend(tints))) }) {
        OutingsTitle(TintedPage.text)
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 14.dp,
            beyondViewportPageCount = 1,
            key = { outings[it].id },
            modifier = Modifier.weight(1f).padding(vertical = 14.dp)
        ) { page ->
            val outing = outings[page]
            OutingCard(outing, crew, tints[page], { onOpenPlace(outing.placeId, it) }, Modifier.leanAway(pager, page))
        }
        dock()
    }
}

/** Dit ce qui remplira l'écran et ramène au plan. */
@Composable
fun EmptyOutingsScreen(onOpenMap: () -> Unit, dock: @Composable () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(ColorPair.BODY.background)) {
        OutingsTitle(ColorPair.BODY.foreground)
        Column(Modifier.weight(1f).padding(horizontal = 20.dp, vertical = 14.dp)) {
            Text(stringResource(R.string.outings_empty))
            BeefButton(
                text = stringResource(R.string.open_map_action),
                onClick = onOpenMap,
                style = ButtonStyle.QUIET,
                modifier = Modifier.padding(top = 20.dp)
            )
        }
        dock()
    }
}

@Composable
private fun OutingsTitle(color: Color) {
    Text(
        text = stringResource(R.string.outings_title),
        color = color,
        style = BeefText.screenTitle,
        modifier = Modifier
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = 22.dp, end = 22.dp, top = 14.dp)
            .semantics { heading() }
    )
}

private fun PagerState.blend(tints: List<Color>): Color {
    val position = (currentPage + currentPageOffsetFraction).coerceIn(0f, tints.lastIndex.toFloat())
    val start = position.toInt()
    return lerp(tints[start], tints[(start + 1).coerceAtMost(tints.lastIndex)], position - start)
}

/** Une photo qui s'éloigne penche et recule un peu. Rien ne bouge si le téléphone réduit les animations. */
@Composable
private fun Modifier.leanAway(pager: PagerState, page: Int): Modifier {
    val isMotionAllowed = remember { ValueAnimator.areAnimatorsEnabled() }
    if (!isMotionAllowed) return this
    return graphicsLayer {
        val distance = (page - pager.currentPage - pager.currentPageOffsetFraction).coerceIn(-1f, 1f)
        rotationZ = distance * SIDE_TILT
        scaleX = 1f - abs(distance) * SIDE_SHRINK
        scaleY = scaleX
    }
}
