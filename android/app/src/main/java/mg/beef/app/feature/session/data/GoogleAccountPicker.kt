package mg.beef.app.feature.session.data

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import mg.beef.app.BuildConfig
import mg.beef.app.feature.session.domain.GoogleAnswer
import mg.beef.app.feature.session.domain.SessionError

/** Ouvre l'écran de choix de compte. [context] doit être une activité : Google s'affiche au-dessus d'elle. */
suspend fun pickGoogleAccount(context: Context, clientId: String = BuildConfig.GOOGLE_CLIENT_ID): GoogleAnswer {
    if (clientId.isEmpty()) return GoogleAnswer.Failed(SessionError.SIGN_IN_NOT_CONFIGURED)
    val option = GetSignInWithGoogleOption.Builder(clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        CredentialManager.create(context).getCredential(context, request).credential.toAnswer()
    } catch (_: GetCredentialCancellationException) {
        GoogleAnswer.Cancelled
    } catch (_: NoCredentialException) {
        GoogleAnswer.Failed(SessionError.NO_GOOGLE_ACCOUNT)
    } catch (_: GetCredentialException) {
        GoogleAnswer.Failed(SessionError.SIGN_IN_REFUSED)
    }
}

private fun Credential.toAnswer(): GoogleAnswer {
    val isGoogle = this is CustomCredential && type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
    if (!isGoogle) return GoogleAnswer.Failed(SessionError.SIGN_IN_REFUSED)
    return try {
        GoogleAnswer.Chosen(GoogleIdTokenCredential.createFrom(data).idToken)
    } catch (_: GoogleIdTokenParsingException) {
        GoogleAnswer.Failed(SessionError.SIGN_IN_REFUSED)
    }
}

/** Après une déconnexion, pour que la prochaine laisse de nouveau choisir le compte. */
suspend fun forgetGoogleAccount(context: Context) {
    try {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
    } catch (_: ClearCredentialException) {
        // Le compte sera seulement proposé d'office la prochaine fois.
    }
}
