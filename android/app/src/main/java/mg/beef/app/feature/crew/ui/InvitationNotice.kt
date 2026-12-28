package mg.beef.app.feature.crew.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.session.domain.Invitation
import mg.beef.app.feature.session.domain.Session

/** Un lien ouvert quand on a déjà une bande ne peut pas agir : on le dit. Sans bande, l'écran d'entrée s'en charge. */
@Composable
fun InvitationNotice(invitation: Invitation?, session: Session) {
    var isAnswered by remember(invitation) { mutableStateOf(invitation?.isNew != true) }
    LaunchedEffect(invitation, session) { if (session == Session.WithoutCrew) isAnswered = true }
    if (invitation == null || isAnswered || session !is Session.InCrew) return
    val crew = session.crew
    val isMine = invitation.code == crew.inviteCode
    NoticeDialog(
        title = stringResource(if (isMine) R.string.invitation_mine_title else R.string.invitation_other_title),
        reason = if (isMine) {
            stringResource(R.string.invitation_mine_reason)
        } else {
            stringResource(R.string.invitation_other_reason, crew.name)
        },
        onDismiss = { isAnswered = true }
    )
}
