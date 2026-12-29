package mg.beef.app.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

/**
 * Seule question posée avant de perdre quelque chose. Le bouton plein garde tout, et fermer revient à [keep].
 * [destroy] est en texte rouge. [name] complète le titre et ce bouton quand la perte touche une personne.
 */
@Composable
fun ConfirmDialog(
    @StringRes title: Int,
    @StringRes reason: Int,
    keep: DialogChoice,
    destroy: DialogChoice,
    name: String? = null
) {
    AlertDialog(
        onDismissRequest = keep.onChoose,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BeefButton(stringResource(keep.label), keep.onChoose, style = ButtonStyle.KEEP)
                BeefButton(namedText(destroy.label, name), destroy.onChoose, style = ButtonStyle.DESTROY)
            }
        },
        title = { Text(namedText(title, name), style = BeefText.sheetTitle) },
        text = { Text(stringResource(reason), style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}

@Composable
private fun namedText(@StringRes text: Int, name: String?): String =
    if (name == null) stringResource(text) else stringResource(text, name)
