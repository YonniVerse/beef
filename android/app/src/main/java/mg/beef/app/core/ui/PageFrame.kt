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
import mg.beef.app.feature.notification.ui.title

private const val MAX_TITLE_LINES = 2

/**
 * Page claire posée sur l'écran : fermeture en haut, contenu qui défile, action principale en bas. Sans [title],
 * la page porte le sien. Avec [step], l'avancement prend la place du titre et la croix devient un retour.
 */
@Composable
fun PageFrame(
    title: String?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    step: PageStep? = null,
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
        PageHeader(title, step, onClose, trailing)
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            content = action
        )
    }
}

@Composable
private fun PageHeader(title: String?, step: PageStep?, onClose: () -> Unit, trailing: (@Composable () -> Unit)?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (step == null || step.number == 1 || step.canStop) {
            RoundButton(R.drawable.ic_close, stringResource(R.string.close_action), onClose)
        } else {
            RoundButton(R.drawable.ic_arrow_left, stringResource(R.string.record_back), onClose)
        }
        Box(Modifier.weight(1f)) {
            // La même marge des deux côtés garde les traits au milieu de l'écran.
            step?.let { StepBar(it, Modifier.padding(end = if (trailing == null) 60.dp else 0.dp)) }
            title?.let {
                Text(
                    text = it,
                    modifier = Modifier.semantics { heading() },
                    style = BeefText.sheetTitle,
                    maxLines = MAX_TITLE_LINES,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}
