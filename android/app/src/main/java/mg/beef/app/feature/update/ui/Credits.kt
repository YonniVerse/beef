package mg.beef.app.feature.update.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import mg.beef.app.R
import mg.beef.app.core.ui.Section
import mg.beef.app.core.ui.TextLink

private const val GOOGLE_LICENSE = "Android Software Development Kit License"
private const val GOOGLE_TERMS = "https://developer.android.com/studio/terms"

private sealed interface Credit {
    val name: String

    /** Son texte est fourni avec l'app. */
    data class Bundled(override val name: String, val license: LicenseText) : Credit

    /** Conditions que seul leur auteur publie. */
    data class Online(override val name: String, val license: String, val url: String) : Credit
}

private val Credits = listOf(
    Credit.Online("OpenStreetMap", "ODbL", "https://www.openstreetmap.org/copyright"),
    Credit.Bundled("Protomaps PMTiles", LicenseText.PMTILES),
    Credit.Bundled("Hanken Grotesk", LicenseText.HANKEN_GROTESK),
    Credit.Bundled("Noto Sans", LicenseText.NOTO_SANS),
    Credit.Bundled("MapLibre Android", LicenseText.MAPLIBRE),
    Credit.Bundled("Jetpack Compose", LicenseText.APACHE),
    Credit.Bundled("AndroidX", LicenseText.APACHE),
    Credit.Bundled("Kotlinx Coroutines", LicenseText.APACHE),
    Credit.Bundled("Kotlinx Serialization", LicenseText.APACHE),
    Credit.Bundled("OkHttp", LicenseText.APACHE),
    Credit.Bundled("Firebase Cloud Messaging", LicenseText.APACHE),
    Credit.Online("googleid", GOOGLE_LICENSE, GOOGLE_TERMS),
    Credit.Online("Google Play services", GOOGLE_LICENSE, GOOGLE_TERMS)
)

@Composable
fun CreditsSection(onOpenLicense: (LicenseText) -> Unit) {
    val uriHandler = LocalUriHandler.current
    Section(stringResource(R.string.about_credits)) {
        Credits.forEach { credit ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                Text(credit.name, fontWeight = FontWeight.SemiBold)
                when (credit) {
                    is Credit.Bundled -> TextLink(credit.license.label, { onOpenLicense(credit.license) })
                    is Credit.Online -> TextLink(credit.license, { uriHandler.openUri(credit.url) })
                }
            }
        }
    }
}
