package mg.beef.app.feature.signin.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.ErrorMessage
import mg.beef.app.core.ui.ScreenColumn
import mg.beef.app.feature.session.ui.SessionAction
import mg.beef.app.feature.session.ui.SessionUiState
import mg.beef.app.feature.session.ui.message

@Composable
fun SignInScreen(uiState: SessionUiState, isExpired: Boolean, onSignIn: () -> Unit, modifier: Modifier = Modifier) {
    val isRunning = uiState.isRunning(SessionAction.SIGN_IN)
    ScreenColumn(modifier, Alignment.Bottom) {
        Image(painterResource(R.drawable.ic_mark), contentDescription = null, modifier = Modifier.size(112.dp))
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.app_name), Modifier.semantics { heading() }, style = BeefText.brand)
        Text(stringResource(R.string.sign_in_promise), style = BeefText.sheetTitle)
        Spacer(Modifier.height(20.dp))
        val reason = if (isExpired) R.string.sign_in_expired else R.string.sign_in_reason
        Text(stringResource(reason), color = ColorPair.SECONDARY.foreground)
        BeefButton(
            text = stringResource(if (isRunning) R.string.sign_in_running else R.string.sign_in_action),
            onClick = onSignIn,
            isEnabled = !uiState.isBusy
        )
        uiState.errorOf(SessionAction.SIGN_IN)?.let { ErrorMessage(stringResource(it.message)) }
    }
}
