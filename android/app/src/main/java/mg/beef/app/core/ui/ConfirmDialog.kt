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
 * [destroy] est en texte rouge.
 */
@Composable
fun ConfirmDialog(@StringRes title: Int, @StringRes reason: Int, keep: DialogChoice, destroy: DialogChoice) {
    AlertDialog(
        onDismissRequest = keep.onChoose,
        confirmButton = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BeefButton(stringResource(keep.label), keep.onChoose, style = ButtonStyle.KEEP)
                BeefButton(stringResource(destroy.label), destroy.onChoose, style = ButtonStyle.DESTROY)
            }
        },
        title = { Text(stringResource(title), style = BeefText.sheetTitle) },
        text = { Text(stringResource(reason), style = BeefText.body) },
        containerColor = ColorPair.BODY.background,
        titleContentColor = ColorPair.BODY.foreground,
        textContentColor = ColorPair.BODY.foreground
    )
}
