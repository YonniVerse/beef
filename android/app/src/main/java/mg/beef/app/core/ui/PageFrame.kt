package mg.beef.app.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mg.beef.app.R

private const val MAX_TITLE_LINES = 2

/** Page claire posée sur l'écran : fermeture en haut, contenu qui défile, action principale en bas. */
@Composable
fun PageFrame(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    titleAction: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    action: @Composable ColumnScope.() -> Unit = {},
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .fillMaxSize()
            // L'écran du dessous reste vivant : aucun appui ne doit l'atteindre.
            .pointerInput(Unit) { }
            .background(ColorPair.BODY.background)
            .safeDrawingPadding()
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            RoundButton(R.drawable.ic_close, stringResource(R.string.close_action), onClose)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    modifier = Modifier.weight(1f, fill = false).semantics { heading() },
                    style = BeefText.sheetTitle,
                    maxLines = MAX_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis
                )
                titleAction?.invoke()
            }
            trailing?.invoke()
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            content = action
        )
    }
}
