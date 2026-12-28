package mg.beef.app.core.ui

import androidx.annotation.PluralsRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Partie d'une page, sous son titre. */
@Composable
fun Section(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = 28.dp)) {
        Text(title, Modifier.padding(bottom = 6.dp).semantics { heading() }, style = BeefText.cardTitle)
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
        Text(number.toString(), Modifier.alignByBaseline().widthIn(min = 44.dp), style = BeefText.sheetTitle)
        Text(sentence.removePrefix("$number "), Modifier.weight(1f).alignByBaseline())
    }
}

/** Ligne qui ouvre une autre page. */
@Composable
fun LinkRow(title: String, detail: String, onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = onOpen).heightIn(min = 56.dp).padding(vertical = 6.dp)) {
        Text(title, style = BeefText.label)
        Text(detail, color = ColorPair.SECONDARY.foreground)
    }
}
