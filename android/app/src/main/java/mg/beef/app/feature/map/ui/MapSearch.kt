package mg.beef.app.feature.map.ui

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ClearButton
import mg.beef.app.core.ui.ColorPair

private const val SEARCH_LENGTH = 60
private val SearchShape = RoundedCornerShape(24.dp)

/** Un lieu, un plat ou un type, cherché sur le téléphone à chaque lettre. [touches] dit quand on y tape. */
@Composable
fun MapSearch(state: TextFieldState, touches: MutableInteractionSource, modifier: Modifier = Modifier) {
    val focusManager = LocalFocusManager.current
    val label = stringResource(R.string.search_label)
    BasicTextField(
        state = state,
        inputTransformation = InputTransformation.maxLength(SEARCH_LENGTH),
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = BeefText.label.copy(color = ColorPair.BODY.foreground),
        cursorBrush = SolidColor(ColorPair.BODY.foreground),
        onKeyboardAction = { focusManager.clearFocus() },
        interactionSource = touches,
        modifier = modifier
            .semantics { contentDescription = label }
            .shadow(6.dp, SearchShape)
            .background(ColorPair.BODY.background)
            .heightIn(min = 48.dp),
        decorator = { inner -> SearchLook(state, inner) }
    )
}

@Composable
private fun SearchLook(state: TextFieldState, inner: @Composable () -> Unit) {
    Row(Modifier.padding(start = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = ColorPair.BODY.foreground)
        Box(Modifier.weight(1f)) {
            if (state.text.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_title),
                    // TalkBack lit déjà le libellé du champ.
                    modifier = Modifier.clearAndSetSemantics { },
                    color = ColorPair.SECONDARY.foreground,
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
