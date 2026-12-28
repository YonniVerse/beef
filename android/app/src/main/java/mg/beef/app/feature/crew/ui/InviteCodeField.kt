package mg.beef.app.feature.crew.ui

import android.content.ClipData
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefMotion
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.pressable
import mg.beef.app.feature.session.domain.InviteCode

private const val COPIED_MILLIS = 2_500L

/** Le code, qu'un appui copie. */
@Composable
fun InviteCodeField(code: InviteCode, modifier: Modifier = Modifier) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var copyCount by remember(code) { mutableIntStateOf(0) }
    var isCopied by remember(code) { mutableStateOf(false) }
    LaunchedEffect(copyCount) {
        if (copyCount == 0) return@LaunchedEffect
        isCopied = true
        delay(COPIED_MILLIS)
        isCopied = false
    }
    val copy: () -> Unit = {
        scope.launch {
            clipboard.setClipEntry(ClipData.newPlainText(null, code.value).toClipEntry())
            copyCount++
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .pressable(copy)
            .copySemantics(code, isCopied)
            .background(ColorPair.FIELD.background, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp),
        Arrangement.spacedBy(6.dp)
    ) {
        Text(code.displayed, color = ColorPair.FIELD.foreground, style = BeefText.screenTitle)
        Crossfade(isCopied, animationSpec = BeefMotion.quick(), label = "Copied") { CopyHint(it) }
    }
}

@Composable
private fun CopyHint(isCopied: Boolean) {
    val color = ColorPair.SECONDARY_FIELD.foreground
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(if (isCopied) R.drawable.ic_check else R.drawable.ic_copy), null, tint = color)
        Text(
            text = stringResource(if (isCopied) R.string.invite_copied else R.string.invite_copy_action),
            color = color,
            style = BeefText.label
        )
    }
}

/** Épelé signe par signe, sinon TalkBack essaie de le prononcer comme un mot. Le retour au code ne s'annonce pas. */
@Composable
private fun Modifier.copySemantics(code: InviteCode, isCopied: Boolean): Modifier {
    val spelled = stringResource(R.string.invite_code_description, code.value.toList().joinToString(", "))
    val copied = stringResource(R.string.invite_copied)
    val action = stringResource(R.string.invite_copy_action)
    return semantics {
        contentDescription = if (isCopied) copied else spelled
        if (isCopied) liveRegion = LiveRegionMode.Polite
        onClick(action, null)
    }
}
