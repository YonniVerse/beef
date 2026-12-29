package mg.beef.app.core.ui

import androidx.annotation.DrawableRes
import androidx.annotation.PluralsRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mg.beef.app.R

private val SECTION_TOP_PADDING = 28.dp
private val INLINE_ICON_SIZE = 20.dp
private val TILE_SHAPE = RoundedCornerShape(20.dp)

/** Donnée affichée dans une tuile de chiffres. */
data class FigureSpec(val number: Int, @PluralsRes val counted: Int, @DrawableRes val icon: Int)

/** Partie d'une page, sous son titre. */
@Composable
fun Section(
    title: String,
    modifier: Modifier = Modifier,
    topPadding: Dp = SECTION_TOP_PADDING,
    content: @Composable () -> Unit
) {
    Column(modifier.fillMaxWidth().padding(top = topPadding)) {
        Text(title, Modifier.padding(bottom = 8.dp).semantics { heading() }, style = BeefText.cardTitle)
        content()
    }
}

@Composable
fun RowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, color = ColorPair.PROGRESS.background)
}

/** « 3 repas ensemble », dont le nombre s'écrit en grand. [counted] donne la phrase, qui commence par ce nombre. */
@Composable
fun FigureRow(number: Int, @PluralsRes counted: Int, modifier: Modifier = Modifier) {
    val sentence = pluralStringResource(counted, number, number)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth().padding(vertical = 9.dp).semantics(mergeDescendants = true) { }
    ) {
        Text(
            text = number.toString(),
            modifier = Modifier.alignByBaseline().widthIn(min = 44.dp),
            style = BeefText.sheetTitle.copy(fontFeatureSettings = "tnum")
        )
        Text(sentence.removePrefix("$number "), Modifier.weight(1f).alignByBaseline())
    }
}

/** Grille compacte de chiffres : 2 colonnes par défaut, 1 en grand texte pour rester lisible. */
@Composable
fun FigureGrid(figures: List<FigureSpec>, modifier: Modifier = Modifier, columns: Int = 2) {
    val perRow = if (isLargeText()) 1 else columns.coerceAtLeast(1)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        figures.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { FigureTile(it, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun FigureTile(spec: FigureSpec, modifier: Modifier = Modifier) {
    val sentence = pluralStringResource(spec.counted, spec.number, spec.number)
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .background(ColorPair.FIELD.background, TILE_SHAPE)
            .padding(horizontal = 14.dp, vertical = 14.dp)
            .semantics(mergeDescendants = true) { }
    ) {
        Icon(
            painterResource(spec.icon),
            contentDescription = null,
            tint = ColorPair.SECONDARY_FIELD.foreground,
            modifier = Modifier.size(INLINE_ICON_SIZE)
        )
        Text(
            text = spec.number.toString(),
            color = ColorPair.FIELD.foreground,
            style = BeefText.screenTitle.copy(fontFeatureSettings = "tnum")
        )
        Text(
            text = sentence.removePrefix("${spec.number} "),
            color = ColorPair.SECONDARY_FIELD.foreground,
            style = BeefText.small
        )
    }
}

/** Ligne qui ouvre une autre page. */
@Composable
fun LinkRow(
    title: String,
    detail: String,
    onOpen: () -> Unit,
    @DrawableRes icon: Int? = null,
    showArrow: Boolean = false
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen).heightIn(min = 56.dp).padding(vertical = 8.dp)
    ) {
        icon?.let {
            Icon(
                painterResource(it),
                contentDescription = null,
                tint = ColorPair.SECONDARY.foreground,
                modifier = Modifier.size(INLINE_ICON_SIZE)
            )
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = BeefText.label)
            Text(detail, color = ColorPair.SECONDARY.foreground)
        }
        if (showArrow) {
            Icon(
                painterResource(R.drawable.ic_arrow_right),
                contentDescription = null,
                tint = ColorPair.SECONDARY.foreground,
                modifier = Modifier.size(INLINE_ICON_SIZE)
            )
        }
    }
}
