package mg.beef.app.feature.taste.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PhotoPlate
import mg.beef.app.core.ui.PhotoSize
import mg.beef.app.core.ui.rememberPhoto
import mg.beef.app.feature.taste.domain.TasteFamily

private val LargestPlate = 248.dp

/** En dessous, on ne reconnaît plus rien dans l'assiette : le mot suffit. */
private val SmallestPlate = 110.dp

/** Place gardée au mot, sur deux lignes au plus. */
private val WordRoom = 150.dp

/** Une photo ne se montre qu'une fois chargée : sans réseau, le mot prend toute la place. */
@Composable
fun TasteQuestion(family: TasteFamily, photo: String?, modifier: Modifier = Modifier) {
    val word = stringResource(family.label).replaceFirstChar(Char::uppercase)
    BoxWithConstraints(modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
        val width = maxWidth
        val plate = minOf(maxHeight - WordRoom, LargestPlate)
        val hasPlate = rememberPhoto(photo, PhotoSize.MEDIUM) != null && plate >= SmallestPlate
        val style = if (hasPlate) BeefText.placeTitle else BeefText.brand
        Column(
            verticalArrangement = Arrangement.spacedBy(26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (hasPlate) PhotoPlate(photo, word, ColorPair.FIELD.background, Modifier.size(plate), rim = 12.dp)
            Text(
                text = word,
                modifier = Modifier.semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                    contentDescription = word
                },
                style = style.fittedTo(word, width),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** Réduit jusqu'à ce que le mot le plus long tienne : « champignons » ne se coupe pas en deux. */
@Composable
private fun TextStyle.fittedTo(text: String, width: Dp): TextStyle {
    val measurer = rememberTextMeasurer()
    val widest = text.split(' ').maxOf { measurer.measure(it, this, softWrap = false).size.width }
    val room = with(LocalDensity.current) { width.toPx() }
    return if (widest <= room) this else copy(fontSize = fontSize * (room / (widest + 1)))
}
