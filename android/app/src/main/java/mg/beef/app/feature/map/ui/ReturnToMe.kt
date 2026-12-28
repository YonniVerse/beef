package mg.beef.app.feature.map.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import mg.beef.app.R
import mg.beef.app.core.ui.DialogChoice
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.feature.addplace.ui.rememberLocationRequest
import mg.beef.app.feature.addplace.ui.rememberLocationRetry
import mg.beef.app.feature.choose.ui.Here

/**
 * « Revenir à moi » : demande l'accès s'il manque, puis amène le plan sur la personne. Un refus ou un échec est
 * expliqué. [onAnswer] dit si l'accès est donné.
 */
@Composable
fun rememberReturnToMe(here: Here, camera: MapCamera, onAnswer: (Boolean) -> Unit): () -> Unit {
    var askCount by remember { mutableIntStateOf(0) }
    var isAnswerDue by rememberSaveable { mutableStateOf(false) }
    val answer: (Boolean) -> Unit = { isAllowed ->
        onAnswer(isAllowed)
        isAnswerDue = true
        askCount += 1
    }
    val ask = rememberLocationRequest(answer)
    val retry = rememberLocationRetry(answer)
    LaunchedEffect(here, askCount) {
        if (askCount == 0 || here !is Here.At) return@LaunchedEffect
        isAnswerDue = false
        camera.glideTo(here.point)
    }
    val problem = here.problem
    if (isAnswerDue && problem != null) {
        val label = if (here is Here.Refused) R.string.around_allow else R.string.around_retry
        NoticeDialog(
            title = stringResource(R.string.locate_action),
            reason = stringResource(problem),
            onDismiss = { isAnswerDue = false },
            action = DialogChoice(label) {
                isAnswerDue = false
                retry()
            }
        )
    }
    return ask
}

private val Here.problem: Int?
    get() = when (this) {
        Here.Refused -> R.string.locate_refused
        Here.NotFound -> R.string.locate_not_found
        Here.OutOfCity -> R.string.locate_out_of_city
        Here.Unknown, Here.Searching, is Here.At -> null
    }
