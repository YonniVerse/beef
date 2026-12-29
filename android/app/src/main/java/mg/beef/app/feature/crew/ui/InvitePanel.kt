package mg.beef.app.feature.crew.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.session.domain.Crew
import mg.beef.app.feature.session.ui.SessionUiState

/** Tant que la bande n'a qu'un membre : inviter d'abord, découvrir les restaurants en attendant. */
@Composable
fun InvitePanel(
    crew: Crew,
    uiState: SessionUiState,
    sign: WaitingSign,
    onExplore: () -> Unit,
    actions: CrewActions,
    modifier: Modifier = Modifier
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(crew.name, Modifier.semantics { heading() }, style = BeefText.screenTitle)
        Text(stringResource(R.string.invite_reason))
        WaitingLine(sign, crew)
        InviteCodeField(crew.inviteCode)
        BeefButton(stringResource(R.string.invite_share_action), rememberInvitation(crew), icon = R.drawable.ic_share)
        Column {
            TextLink(stringResource(R.string.waiting_explore), onExplore)
            // Une bande créée par erreur empêcherait de rejoindre celle d'un pote.
            LeaveAction(uiState, actions)
        }
    }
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
