package mg.beef.app.feature.crew.ui

import androidx.compose.runtime.Composable
import mg.beef.app.R
import mg.beef.app.core.ui.ConfirmDialog
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.feature.session.domain.SessionError
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState

/** Une note ou un repas commencé n'existe que sur ce téléphone : le garder est le choix mis en avant. */
@Composable
fun UnfinishedEntryDialog(uiState: SessionUiState, action: SessionAction, onContinue: () -> Unit, onKeep: () -> Unit) {
    if (uiState.errorOf(action) != SessionError.UNFINISHED_ENTRY) return
    val anyway = when (action) {
        SessionAction.SIGN_IN -> R.string.rating_lose_sign_in
        SessionAction.SIGN_OUT -> R.string.rating_lose_sign_out
        SessionAction.DELETE_ACCOUNT -> R.string.rating_lose_delete
        else -> R.string.rating_lose_leave
    }
    val isOtherAccount = action == SessionAction.SIGN_IN
    ConfirmDialog(
        title = R.string.rating_unfinished_title,
        reason = if (isOtherAccount) R.string.rating_of_other_account else R.string.error_unfinished_rating,
        keep = DialogChoice(R.string.rating_keep, onKeep),
        destroy = DialogChoice(anyway, onContinue)
    )
}
