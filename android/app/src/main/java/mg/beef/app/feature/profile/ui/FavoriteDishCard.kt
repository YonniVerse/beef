package mg.beef.app.feature.profile.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.HomeVeil
import mg.beef.app.core.ui.PhotoOrInitial
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.TintedPage
import mg.beef.app.core.ui.photoScrim
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.profile.domain.FavoriteDish

private val CardShape = RoundedCornerShape(30.dp)
private val CardHeight = 280.dp

/** Le plat que j'ai le mieux noté, sur la photo de ce repas. Il ouvre le repas. */
@Composable
fun FavoriteDishCard(favorite: FavoriteDish, onOpen: () -> Unit) = Section(stringResource(R.string.profile_favorite)) {
    Box(
        contentAlignment = Alignment.BottomStart,
        modifier = Modifier.fillMaxWidth().pressable(onOpen).clip(CardShape).heightIn(min = CardHeight)
    ) {
        PhotoOrInitial(favorite.photo, favorite.name, HomeVeil.backdrop, Modifier.matchParentSize())
        Column(Modifier.fillMaxWidth().photoScrim(HomeVeil.backdrop).padding(20.dp)) {
            Text(favorite.name, color = TintedPage.text, style = BeefText.sheetTitle)
            Text(
                text = stringResource(R.string.profile_favorite_detail, favorite.placeName, favorite.taste),
                modifier = Modifier.padding(top = 4.dp),
                color = TintedPage.text
            )
        }
    }
}
