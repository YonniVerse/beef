package mg.beef.app.feature.update.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.R
import mg.beef.app.core.ui.BeefButton
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ButtonState
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.NoticeDialog
import mg.beef.app.core.ui.TextLink
import mg.beef.app.core.ui.isLargeText
import mg.beef.app.feature.update.data.InstallError
import mg.beef.app.feature.update.data.InstallPhase
import mg.beef.app.feature.update.data.InstallState
import mg.beef.app.feature.update.data.UpdateState
import mg.beef.app.feature.update.domain.Release
import mg.beef.app.feature.update.domain.UpdateDecision

private val StripShape = RoundedCornerShape(24.dp)
private val COMPACT_STRIP_WIDTH = 500.dp
private val WIDE_BUTTON_WIDTH = 240.dp

/** La mise à jour proposée sur l'accueil, au-dessus de la barre. */
@Composable
fun UpdateStrip(viewModel: UpdateViewModel = viewModel(factory = UpdateViewModel.Factory)) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installation by viewModel.installation.collectAsStateWithLifecycle()
    UpdateStrip(state, installation, rememberUpdateAction(viewModel), viewModel::dismiss)
}

@Composable
fun UpdateStrip(
    state: UpdateState,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    onLater: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    state.decisionToShow?.let { decision ->
        decision.releaseToShow()?.let { release ->
            UpdateStripContent(decision, release, installation, onInstall, onLater, modifier)
        }
    }
}

@Composable
private fun UpdateStripContent(
    decision: UpdateDecision,
    release: Release,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    onLater: (Int) -> Unit,
    modifier: Modifier
) {
    val sides = WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal)
    BoxWithConstraints(
        modifier
            .background(ColorPair.BODY.background)
            .windowInsetsPadding(sides)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp)
            .fillMaxWidth()
            .background(ColorPair.FIELD.background, StripShape)
            .heightIn(min = 60.dp)
            .padding(horizontal = 13.dp, vertical = 8.dp)
    ) {
        val compact = maxWidth < COMPACT_STRIP_WIDTH || isLargeText()
        if (compact) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UpdateStripText(decision, release, installation, Modifier.fillMaxWidth())
                UpdateStripActions(decision, release, installation, onInstall, onLater, isCompact = true)
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                UpdateStripText(decision, release, installation, Modifier.weight(1f))
                UpdateStripActions(decision, release, installation, onInstall, onLater, isCompact = false)
            }
        }
    }
}

@Composable
private fun UpdateStripActions(
    decision: UpdateDecision,
    release: Release,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    onLater: (Int) -> Unit,
    isCompact: Boolean
) {
    val later: @Composable () -> Unit = {
        if (decision is UpdateDecision.Available) {
            TextLink(stringResource(R.string.update_later), { onLater(release.versionCode) })
        }
    }
    if (isLargeText()) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            InstallButton(release, installation, onInstall)
            later()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Le bouton prend ce qui reste : sans ce partage, il ne laisserait aucune place à « Plus tard ».
            val width = if (isCompact) Modifier.weight(1f) else Modifier.width(WIDE_BUTTON_WIDTH)
            InstallButton(release, installation, onInstall, width)
            later()
        }
    }
}

@Composable
private fun UpdateStripText(
    decision: UpdateDecision,
    release: Release,
    installation: InstallState,
    modifier: Modifier
) {
    val title = when (decision) {
        is UpdateDecision.Available -> stringResource(R.string.update_available, release.version)
        is UpdateDecision.Minimum -> stringResource(R.string.update_minimum, release.version)
        UpdateDecision.UpToDate -> return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = BeefText.label)
        when (val phase = installation.phase) {
            is InstallPhase.Failed -> Text(stringResource(phase.error.message), style = BeefText.body)

            is InstallPhase.Downloading, InstallPhase.AwaitingUser ->
                Text(stringResource(R.string.update_will_close), style = BeefText.body)

            else -> Text(release.changes.first(), style = BeefText.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun InstallButton(
    release: Release,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    modifier: Modifier = Modifier
) {
    val text = when (val phase = installation.phase) {
        is InstallPhase.Downloading ->
            phase.percent?.let { stringResource(R.string.update_downloading_percent, it) }
                ?: stringResource(R.string.update_downloading)

        InstallPhase.AwaitingUser -> stringResource(R.string.update_confirm)

        else -> stringResource(R.string.update_install)
    }
    BeefButton(
        text,
        { onInstall(release) },
        modifier,
        isEnabled = !installation.isDownloading,
        state = if (installation.isDownloading) ButtonState.WAITING else ButtonState.READY
    )
}

@Composable
fun UpdateStatus(
    state: UpdateState,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    onCheck: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        when (val decision = state.decision) {
            is UpdateDecision.Available -> UpdateAction(decision.release, installation, onInstall) {
                stringResource(R.string.update_available, decision.release.version)
            }

            is UpdateDecision.Minimum -> UpdateAction(decision.release, installation, onInstall) {
                stringResource(R.string.update_minimum, decision.release?.version.orEmpty())
            }

            UpdateDecision.UpToDate -> Text(stringResource(R.string.update_latest), style = BeefText.body)

            null -> Unit
        }
        if (state.checkFailed) {
            Text(stringResource(R.string.update_check_failed), color = ColorPair.DESTROY.foreground)
        }
        TextLink(
            stringResource(if (state.isChecking) R.string.update_checking else R.string.update_check),
            onCheck,
            isEnabled = !state.isChecking
        )
    }
}

@Composable
private fun UpdateAction(
    release: Release?,
    installation: InstallState,
    onInstall: (Release) -> Unit,
    label: @Composable () -> String
) {
    Text(label(), style = BeefText.body)
    release?.let {
        val error = (installation.phase as? InstallPhase.Failed)?.error
        if (error != null) Text(stringResource(error.message), color = ColorPair.DESTROY.foreground)
        InstallButton(it, installation, onInstall)
    }
}

@Composable
fun UpdateNewsNotice(release: Release, onDismiss: () -> Unit) = NoticeDialog(
    title = stringResource(R.string.update_news_title, release.version),
    reason = release.changes.joinToString("\n"),
    onDismiss = onDismiss,
    dismissText = R.string.update_news_close
)

private fun UpdateDecision.releaseToShow(): Release? = when (this) {
    is UpdateDecision.Available -> release
    is UpdateDecision.Minimum -> release
    UpdateDecision.UpToDate -> null
}

private val InstallError.message: Int
    get() = when (this) {
        InstallError.DOWNLOAD -> R.string.update_download_failed
        InstallError.WRONG_PACKAGE -> R.string.update_wrong_package
        InstallError.WRONG_VERSION -> R.string.update_wrong_version
        InstallError.SIGNATURE -> R.string.update_install_signature
        InstallError.STORAGE -> R.string.update_install_storage
        InstallError.BLOCKED -> R.string.update_install_blocked
        InstallError.OTHER -> R.string.update_install_failed
    }
