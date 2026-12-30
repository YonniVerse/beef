package mg.beef.app.feature.update.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mg.beef.app.BuildConfig
import mg.beef.app.R
import mg.beef.app.core.ui.BeefText
import mg.beef.app.core.ui.ColorPair
import mg.beef.app.core.ui.PageFrame
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.TextLink
import mg.beef.app.feature.update.data.InstallState
import mg.beef.app.feature.update.data.UpdateState
import mg.beef.app.feature.update.domain.Release

@Composable
fun AboutScreen(
    onClose: () -> Unit,
    onOpenPhotoCredits: () -> Unit,
    onOpenLicense: (LicenseText) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpdateViewModel = viewModel(factory = UpdateViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installation by viewModel.installation.collectAsStateWithLifecycle()
    val install = rememberUpdateAction(viewModel)
    LaunchedEffect(state.newsToShow) { if (state.newsToShow != null) viewModel.markNewsSeen() }
    PageFrame(stringResource(R.string.about_title), onClose, modifier) {
        AboutContent(state, installation, install, viewModel::checkNow, onOpenPhotoCredits, onOpenLicense)
    }
}

@Composable
private fun AboutContent(
    state: UpdateState,
    installation: InstallState,
    install: (Release) -> Unit,
    onCheck: () -> Unit,
    onOpenPhotoCredits: () -> Unit,
    onOpenLicense: (LicenseText) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text(stringResource(R.string.about_brand), style = BeefText.sheetTitle)
        Text(stringResource(R.string.about_tagline), style = BeefText.body)
        Text(
            stringResource(R.string.about_installed_version, BuildConfig.VERSION_NAME),
            color = ColorPair.SECONDARY.foreground
        )
        Section(stringResource(R.string.about_update)) { UpdateStatus(state, installation, install, onCheck) }
        News(state.releases.filter { it.versionCode <= state.installedVersionCode })
        AboutLinks(onOpenPhotoCredits)
        BeefLicense { onOpenLicense(LicenseText.BEEF) }
        CreditsSection(onOpenLicense)
    }
}

@Composable
private fun AboutLinks(onOpenPhotoCredits: () -> Unit) {
    Section(stringResource(R.string.about_links)) {
        val uriHandler = LocalUriHandler.current
        TextLink(stringResource(R.string.about_privacy), { uriHandler.openUri(PRIVACY_URL) })
        TextLink(stringResource(R.string.about_source), { uriHandler.openUri(SOURCE_URL) })
        TextLink(stringResource(R.string.about_photo_credits), onOpenPhotoCredits)
    }
}

@Composable
private fun BeefLicense(onOpen: () -> Unit) {
    Section(stringResource(R.string.about_license)) {
        Text(stringResource(R.string.about_license_body), style = BeefText.body)
        TextLink(stringResource(R.string.about_license_link), onOpen)
        Text(stringResource(R.string.about_copyright), color = ColorPair.SECONDARY.foreground)
    }
}

@Composable
private fun News(releases: List<Release>) {
    if (releases.isEmpty()) return
    Section(stringResource(R.string.about_news)) {
        releases.forEach { release ->
            Text(stringResource(R.string.about_news_version, release.version), fontWeight = FontWeight.SemiBold)
            release.changes.forEach { Text(it, style = BeefText.body, modifier = Modifier.padding(top = 8.dp)) }
        }
    }
}

private const val PRIVACY_URL = "https://beefapp.pages.dev/confidentialite/"
private const val SOURCE_URL = "https://github.com/YonniVerse/beef"
