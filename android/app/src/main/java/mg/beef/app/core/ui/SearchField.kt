package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLength
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.feature.meal.ui.label

private const val SEARCH_LENGTH = 60
val SearchShape = RoundedCornerShape(24.dp)

/** Recherche en pastille. [hint] s'efface à la première lettre ; TalkBack lit [label]. */
@Composable
fun SearchField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    hint: String = label,
    colors: ColorPair = ColorPair.FIELD,
    touches: MutableInteractionSource = remember { MutableInteractionSource() }
) {
    val focusManager = LocalFocusManager.current
    BasicTextField(
        state = state,
        inputTransformation = InputTransformation.maxLength(SEARCH_LENGTH),
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = BeefText.label.copy(color = colors.foreground),
        cursorBrush = SolidColor(colors.foreground),
        onKeyboardAction = { focusManager.clearFocus() },
        interactionSource = touches,
        modifier = modifier
            .semantics { contentDescription = label }
            .background(colors.background, SearchShape)
            .heightIn(min = 48.dp),
        decorator = { inner -> SearchLook(state, hint, colors, inner) }
    )
}

@Composable
private fun SearchLook(state: TextFieldState, hint: String, colors: ColorPair, inner: @Composable () -> Unit) {
    val quiet = if (colors == ColorPair.FIELD) ColorPair.SECONDARY_FIELD else ColorPair.SECONDARY
    Row(Modifier.padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = colors.foreground)
        Box(Modifier.weight(1f)) {
            if (state.text.isEmpty()) {
                Text(
                    text = hint,
                    // TalkBack lit déjà le libellé du champ.
                    modifier = Modifier.clearAndSetSemantics { },
                    color = quiet.foreground,
                    style = BeefText.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            inner()
        }
        if (state.text.isNotEmpty()) ClearButton(state::clearText)
    }
}
