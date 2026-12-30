package mg.beef.app.feature.budget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.byValue
import androidx.compose.foundation.text.input.insert
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.feature.menu.ui.formatAmount

private const val MOST_DIGITS = 7
private const val GROUP = 3

/** Au-delà, le chiffre rétrécit pour rester entier à l'écran. */
private const val WIDEST_LARGE = 6

/** Un montant collé garde ses chiffres, sans ses espaces ni ses zéros de tête. */
private val DigitsOnly = InputTransformation.byValue { _, typed ->
    typed.filter { it in '0'..'9' }.trimStart('0').take(MOST_DIGITS)
}

/** La même espace que [formatAmount]. */
private val Grouped = OutputTransformation {
    for (index in length - GROUP downTo 1 step GROUP) insert(index, "\u202F")
}

/** La somme en très grand : on la touche pour la taper. */
@Composable
fun AmountField(state: TextFieldState, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.budget_amount_label)
    val focus = LocalFocusManager.current
    val style = if (state.text.length > WIDEST_LARGE) BeefText.placeTitle else BeefText.brand
    BasicTextField(
        state = state,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        inputTransformation = DigitsOnly,
        outputTransformation = Grouped,
        textStyle = style.copy(color = ColorPair.BODY.foreground),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
        onKeyboardAction = { focus.clearFocus() },
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(ColorPair.BODY.foreground),
        decorator = { field -> AmountLine(state.ariary, style, field) }
    )
}

/** L'unité suit le chiffre, et les deux restent au milieu. */
@Composable
private fun AmountLine(ariary: Long, style: TextStyle, field: @Composable () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).clearAndSetSemantics { }
    ) {
        Box(Modifier.alignByBaseline()) {
            // Ce texte donne sa largeur au champ. Il ne se voit que si rien n'est tapé.
            Text(
                text = formatAmount(ariary),
                modifier = Modifier.padding(end = 6.dp),
                color = if (ariary == 0L) ColorPair.SECONDARY.foreground else Color.Transparent,
                style = style,
                maxLines = 1
            )
            Box(Modifier.matchParentSize()) { field() }
        }
        Text(
            text = stringResource(R.string.budget_unit),
            modifier = Modifier.alignByBaseline(),
            color = ColorPair.SECONDARY.foreground,
            style = BeefText.sheetTitle
        )
    }
}
