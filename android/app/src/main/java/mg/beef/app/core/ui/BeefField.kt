package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R

private val FieldShape = RoundedCornerShape(18.dp)

/** Le libellé reste visible pendant la saisie, l'erreur s'écrit dessous. [isSearch] ajoute une croix pour vider. */
@Composable
fun BeefField(
    state: TextFieldState,
    label: String,
    maxLength: Int,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    errorMessage: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    lines: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    isSearch: Boolean = false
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
                .heightIn(min = 54.dp),
            decorator = { inner ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp)) { inner() }
                    if (isSearch && state.text.isNotEmpty()) ClearButton(state::clearText)
                }
            }
        )
        errorMessage?.let { ErrorMessage(it) }
    }
}

@Composable
internal fun ClearButton(onClear: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClear)
    ) {
        Icon(
            painterResource(R.drawable.ic_close),
            stringResource(R.string.search_clear),
            tint = ColorPair.FIELD.foreground
        )
    }
}
