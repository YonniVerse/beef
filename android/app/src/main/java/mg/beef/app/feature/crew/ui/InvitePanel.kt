package mg.beef.app.feature.crew.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.toClipEntry
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

/** Sur le bas de la carte tant que la bande n'a qu'un membre : la seule chose à faire est d'inviter quelqu'un. */
@Composable
fun InvitePanel(
    crew: Crew,
    uiState: SessionUiState,
    onRefresh: () -> Unit,
    actions: CrewActions,
    modifier: Modifier = Modifier
) {
    val isRunning = uiState.isRunning(SessionAction.REFRESH_CREW)
    var hasLooked by rememberSaveable { mutableStateOf(false) }
    val refresh = {
        hasLooked = true
        onRefresh()
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.verticalScroll(rememberScrollState())
    ) {
        Text(crew.name, Modifier.semantics { heading() }, style = BeefText.screenTitle)
        Text(stringResource(R.string.invite_reason))
        CodeLabel(crew.inviteCode)
        InviteActions(crew)
        BeefButton(
            text = stringResource(if (isRunning) R.string.invite_refresh_running else R.string.invite_refresh_action),
            onClick = refresh,
            isEnabled = !uiState.isBusy,
            style = ButtonStyle.QUIET
        )
        // Quelqu'un d'arrivé aurait fermé ce panneau.
        if (hasLooked && uiState.status == null) ErrorMessage(stringResource(R.string.invite_nobody))
        ActionError(uiState, SessionAction.REFRESH_CREW)
        // Une bande créée par erreur empêcherait de rejoindre celle d'un pote.
        LeaveAction(uiState, actions)
    }
}

@Composable
fun CodeLabel(code: InviteCode) {
    // Épelé signe par signe, sinon TalkBack essaie de le prononcer comme un mot.
    val spelled = stringResource(R.string.invite_code_description, code.value.toList().joinToString(", "))
    Text(
        text = code.displayed,
        color = ColorPair.FIELD.foreground,
        style = BeefText.screenTitle,
        modifier = Modifier
            .fillMaxWidth()
            .background(ColorPair.FIELD.background, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 14.dp)
            .semantics { contentDescription = spelled }
    )
}

@Composable
fun InviteActions(crew: Crew) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var isCopied by remember(crew.inviteCode) { mutableStateOf(false) }

    BeefButton(stringResource(R.string.invite_share_action), rememberInvitation(crew))
    BeefButton(
        text = stringResource(if (isCopied) R.string.invite_copied else R.string.invite_copy_action),
        onClick = {
            scope.launch {
                clipboard.setClipEntry(ClipData.newPlainText(null, crew.inviteCode.value).toClipEntry())
                isCopied = true
            }
        },
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        style = ButtonStyle.QUIET
    )
}

/** Ouvre le partage du téléphone avec le code et le lien. */
@Composable
fun rememberInvitation(crew: Crew): () -> Unit {
    val context = LocalContext.current
    val invitation = stringResource(R.string.invite_message, crew.name, crew.inviteCode.displayed, crew.inviteCode.link)
    return { context.share(invitation) }
}

private fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, null))
}
