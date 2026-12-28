package mg.beef.app.feature.crew.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.ScreenColumn
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

/** [invitedCode] vient d'un lien d'invitation : il reste à confirmer. */
@Composable
fun CrewScreen(
    uiState: SessionUiState,
    onCreate: (String) -> Unit,
    onJoin: (String) -> Unit,
    actions: CrewActions,
    modifier: Modifier = Modifier,
    invitedCode: String = ""
) {
    ScreenColumn(modifier) {
        Text(stringResource(R.string.crew_title), Modifier.semantics { heading() }, style = BeefText.screenTitle)
        Text(stringResource(R.string.crew_reason))
        CrewForm(CreateForm, uiState, onCreate, Modifier.padding(top = 12.dp))
        CrewForm(JoinForm, uiState, onJoin, Modifier.padding(top = 28.dp), start = invitedCode)
        SignOutAction(uiState, actions, Modifier.padding(top = 28.dp))
    }
}

/** Pour qui s'est trompé de compte. */
@Composable
fun SignOutAction(
    uiState: SessionUiState,
    actions: CrewActions,
    modifier: Modifier = Modifier,
    @StringRes text: Int = R.string.sign_out_action
) {
    val isRunning = uiState.isRunning(SessionAction.SIGN_OUT)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BeefButton(
            text = stringResource(if (isRunning) R.string.sign_out_running else text),
            onClick = { actions.onSignOut(false) },
            isEnabled = !uiState.isBusy,
            style = ButtonStyle.QUIET
        )
        ActionError(uiState, SessionAction.SIGN_OUT)
    }
    UnfinishedEntryDialog(uiState, SessionAction.SIGN_OUT, { actions.onSignOut(true) }, actions.onKeepRating)
}

private class FormTexts(val title: Int, val label: Int, val submit: Int, val running: Int)

private class FormSpec(
    val action: SessionAction,
    val texts: FormTexts,
    val maxLength: Int,
    val capitalization: KeyboardCapitalization,
    val buttonStyle: ButtonStyle
)

private val CreateForm = FormSpec(
    action = SessionAction.CREATE_CREW,
    texts = FormTexts(
        title = R.string.crew_create_title,
        label = R.string.crew_name_label,
        submit = R.string.crew_create_action,
        running = R.string.crew_create_running
    ),
    maxLength = CrewName.MAX_LENGTH,
    capitalization = KeyboardCapitalization.Sentences,
    buttonStyle = ButtonStyle.MAIN
)

private val JoinForm = FormSpec(
    action = SessionAction.JOIN_CREW,
    texts = FormTexts(
        title = R.string.crew_join_title,
        label = R.string.crew_code_label,
        submit = R.string.crew_join_action,
        running = R.string.crew_join_running
    ),
    maxLength = InviteCode.MAX_TYPED_LENGTH,
    capitalization = KeyboardCapitalization.Characters,
    buttonStyle = ButtonStyle.QUIET
)

@Composable
private fun CrewForm(
    form: FormSpec,
    uiState: SessionUiState,
    onSubmit: (String) -> Unit,
    modifier: Modifier = Modifier,
    start: String = ""
) {
    // Un lien ouvert pendant que l'écran est là remplit aussi le champ.
    val typed = key(start) { rememberTextFieldState(start) }
    val submit = { onSubmit(typed.text.toString()) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(form.texts.title), Modifier.semantics { heading() }, style = BeefText.cardTitle)
        BeefField(
            state = typed,
            label = stringResource(form.texts.label),
            maxLength = form.maxLength,
            onSubmit = submit,
            errorMessage = uiState.errorOf(form.action)?.let { stringResource(it.message) },
            keyboardOptions = KeyboardOptions(
                capitalization = form.capitalization,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done
            )
        )
        BeefButton(
            text = stringResource(if (uiState.isRunning(form.action)) form.texts.running else form.texts.submit),
            onClick = submit,
            isEnabled = !uiState.isBusy,
            style = form.buttonStyle
        )
    }
}
