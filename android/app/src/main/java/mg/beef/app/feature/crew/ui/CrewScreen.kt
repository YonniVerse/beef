package mg.beef.app.feature.crew.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.drop
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefField
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ButtonStyle
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.ScreenColumn
import mg.beef.app.feature.session.domain.CrewName
import mg.beef.app.feature.session.domain.InviteCode
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

/** [invitedCode] vient d'un lien d'invitation : il reste à confirmer, et c'est alors la première chose à faire. */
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
        val forms = if (invitedCode.isEmpty()) listOf(CreateForm, JoinForm) else listOf(JoinForm, CreateForm)
        forms.forEachIndexed { index, form ->
            key(form) {
                CrewForm(
                    form = form,
                    uiState = uiState,
                    onSubmit = if (form == JoinForm) onJoin else onCreate,
                    onCorrect = actions.onDismissError,
                    modifier = Modifier.padding(top = if (index == 0) 12.dp else 28.dp),
                    start = if (form == JoinForm) invitedCode else "",
                    buttonStyle = if (index == 0) ButtonStyle.MAIN else ButtonStyle.QUIET
                )
            }
        }
        SignOutAction(uiState, actions, Modifier.padding(top = 28.dp))
    }
}

/** Pour qui s'est trompé de compte. */
@Composable
fun SignOutAction(
    uiState: SessionUiState,
    actions: CrewActions,
    modifier: Modifier = Modifier,
    @StringRes text: Int = R.string.sign_out_action,
    @DrawableRes icon: Int? = null
) {
    val isRunning = uiState.isRunning(SessionAction.SIGN_OUT)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        BeefButton(
            text = stringResource(if (isRunning) R.string.sign_out_running else text),
            onClick = { actions.onSignOut(false) },
            isEnabled = !uiState.isBusy,
            style = ButtonStyle.QUIET,
            state = if (isRunning) ButtonState.WAITING else ButtonState.READY,
            icon = icon
        )
        ActionError(uiState, SessionAction.SIGN_OUT)
    }
    UnfinishedEntryDialog(uiState, SessionAction.SIGN_OUT, { actions.onSignOut(true) }, actions.onDismissError)
}

private class FormTexts(val title: Int, val label: Int, val submit: Int, val running: Int)

private class FormSpec(
    val action: SessionAction,
    val texts: FormTexts,
    val maxLength: Int,
    val capitalization: KeyboardCapitalization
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
    capitalization = KeyboardCapitalization.Sentences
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
    capitalization = KeyboardCapitalization.Characters
)

@Composable
private fun CrewForm(
    form: FormSpec,
    uiState: SessionUiState,
    onSubmit: (String) -> Unit,
    onCorrect: () -> Unit,
    modifier: Modifier,
    start: String,
    buttonStyle: ButtonStyle
) {
    // Un lien ouvert pendant que l'écran est là remplit aussi le champ.
    val typed = key(start) { rememberTextFieldState(start) }
    val submit = { onSubmit(typed.text.toString()) }
    val error = uiState.errorOf(form.action)
    val correct by rememberUpdatedState { if (error != null) onCorrect() }
    LaunchedEffect(typed) { snapshotFlow { typed.text.toString() }.drop(1).collect { correct() } }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(form.texts.title), Modifier.semantics { heading() }, style = BeefText.cardTitle)
        BeefField(
            state = typed,
            label = stringResource(form.texts.label),
            maxLength = form.maxLength,
            onSubmit = submit,
            errorMessage = error?.let { stringResource(it.message) },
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
            style = buttonStyle,
            state = if (uiState.isRunning(form.action)) ButtonState.WAITING else ButtonState.READY
        )
    }
}
