package mg.beef.app.feature.place.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.RoundButton
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.nameLines
import mg.beef.app.feature.place.domain.Place

private val ColoringDistance = 60.dp

/** La barre prend sa couleur au rythme du doigt, juste quand le grand titre passe dessous. */
@Composable
fun PlaceTopBar(
    place: Place,
    tint: Color,
    actions: PlaceActions,
    scrolled: Density.() -> Float,
    titleTop: Dp,
    modifier: Modifier = Modifier
) {
    val shownShare: Density.(Float) -> Float = { barHeight ->
        ((scrolled() - titleTop.toPx() + barHeight) / ColoringDistance.toPx()).coerceIn(0f, 1f)
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .drawBehind { drawRect(tint, alpha = shownShare(size.height)) }
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        RoundButton(R.drawable.ic_close, stringResource(R.string.close_action), actions.onClose)
        Text(
            text = place.name,
            color = TintedPage.text,
            style = BeefText.cardTitle,
            maxLines = nameLines(),
            overflow = TextOverflow.Ellipsis,
            // Le grand titre est déjà lu par TalkBack.
            modifier = Modifier
                .weight(1f)
                .clearAndSetSemantics { }
                .graphicsLayer { alpha = shownShare(size.height) }
        )
        FavoriteButton(place.isFavorite, actions.onFavorite)
    }
}
