package mg.beef.app.feature.map.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.SearchField
import mg.beef.app.core.ui.SearchShape

/** Un lieu, un plat ou un type, cherché sur le téléphone à chaque lettre. [touches] dit quand on y tape. */
@Composable
fun MapSearch(state: TextFieldState, touches: MutableInteractionSource, modifier: Modifier = Modifier) = SearchField(
    state = state,
    label = stringResource(R.string.search_label),
    modifier = modifier.shadow(6.dp, SearchShape),
    hint = stringResource(R.string.search_title),
    colors = ColorPair.BODY,
    touches = touches
)
