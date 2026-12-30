package mg.beef.app.feature.update.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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

private data class Credit(val name: String, val license: String, val url: String)

private val Credits = listOf(
    Credit("OpenStreetMap", "ODbL", "https://www.openstreetmap.org/copyright"),
    Credit("Protomaps PMTiles", "BSD-3-Clause", "https://github.com/protomaps/PMTiles/blob/main/LICENSE"),
    Credit("Hanken Grotesk", "OFL-1.1", "https://scripts.sil.org/OFL"),
    Credit("Noto Sans", "OFL-1.1", "https://scripts.sil.org/OFL"),
    Credit("MapLibre Android", "BSD-2-Clause", "https://github.com/maplibre/maplibre-native/blob/main/LICENSE"),
    Credit("Jetpack Compose", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("AndroidX", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("Room", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("WorkManager", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("Kotlinx Coroutines", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("Kotlinx Serialization", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("OkHttp", "Apache-2.0", "https://square.github.io/okhttp/"),
    Credit("Credential Manager", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("googleid", "Android Software Development Kit License", "https://developer.android.com/studio/terms"),
    Credit(
        "Google Play services",
        "Android Software Development Kit License",
        "https://developer.android.com/studio/terms"
    ),
    Credit("Firebase Cloud Messaging", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("AndroidX ExifInterface", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0"),
    Credit("AndroidX Navigation", "Apache-2.0", "https://www.apache.org/licenses/LICENSE-2.0")
)

@Composable
fun AboutScreen(
    onClose: () -> Unit,
    onOpenPhotoCredits: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UpdateViewModel = viewModel(factory = UpdateViewModel.Factory)
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val installation by viewModel.installation.collectAsStateWithLifecycle()
    val install = rememberUpdateAction(viewModel)
    LaunchedEffect(state.newsToShow) { if (state.newsToShow != null) viewModel.markNewsSeen() }
    PageFrame(stringResource(R.string.about_title), onClose, modifier) {
        AboutContent(state, installation, install, viewModel::checkNow, onOpenPhotoCredits)
    }
}

@Composable
private fun AboutContent(
    state: UpdateState,
    installation: InstallState,
    install: (Release) -> Unit,
    onCheck: () -> Unit,
    onOpenPhotoCredits: () -> Unit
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
        BeefLicense()
        Section(stringResource(R.string.about_credits)) { Credits.forEach { CreditLine(it) } }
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
private fun BeefLicense() {
    Section(stringResource(R.string.about_license)) {
        val uriHandler = LocalUriHandler.current
        Text(stringResource(R.string.about_license_body), style = BeefText.body)
        TextLink(stringResource(R.string.about_license_link), { uriHandler.openUri(LICENSE_URL) })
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

@Composable
private fun CreditLine(credit: Credit) {
    val uriHandler = LocalUriHandler.current
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(credit.name, fontWeight = FontWeight.SemiBold)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TextLink(credit.license, { uriHandler.openUri(credit.url) })
        }
    }
}

private const val PRIVACY_URL = "https://beefapp.pages.dev/confidentialite/"
private const val SOURCE_URL = "https://github.com/YonniVerse/beef"
private const val LICENSE_URL = "$SOURCE_URL/blob/main/LICENSE"
