package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private val FieldShape = RoundedCornerShape(18.dp)

/** Le libellé reste visible pendant la saisie, l'erreur s'écrit dessous. */
@Composable
fun BeefField(
    state: TextFieldState,
    label: String,
    maxLength: Int,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    lines: TextFieldLineLimits = TextFieldLineLimits.SingleLine
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isOutlined = isFocused || errorMessage != null
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // TalkBack lit déjà ce libellé avec le champ.
        Text(label, style = BeefText.label, modifier = Modifier.clearAndSetSemantics { })
        BasicTextField(
            state = state,
            inputTransformation = InputTransformation.maxLength(maxLength),
            lineLimits = lines,
            textStyle = BeefText.body.copy(color = ColorPair.FIELD.foreground),
            cursorBrush = SolidColor(ColorPair.FIELD.foreground),
            keyboardOptions = keyboardOptions,
            onKeyboardAction = { onSubmit() },
            interactionSource = interactions,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    errorMessage?.let { error(it) }
                }
                .background(ColorPair.FIELD.background, FieldShape)
                .then(if (isOutlined) Modifier.border(2.dp, ColorPair.FIELD.foreground, FieldShape) else Modifier)
                .heightIn(min = 54.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
        )
        errorMessage?.let { ErrorMessage(it) }
    }
}
