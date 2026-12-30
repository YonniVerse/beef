package mg.beef.app.feature.update

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.ui.ScreenRule
import mg.beef.app.feature.update.data.AndroidUpdateInstaller
import mg.beef.app.feature.update.data.UpdateFetcher
import mg.beef.app.feature.update.data.UpdateManager
import mg.beef.app.feature.update.data.UpdateMemory
import mg.beef.app.feature.update.ui.AboutScreen
import mg.beef.app.feature.update.ui.LicenseText
import mg.beef.app.feature.update.ui.UpdateViewModel
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w393dp-h786dp")
class AboutScreenTest {
    @get:Rule
    val screen = ScreenRule()

    @Test
    fun `les liens et les licences ouvrent les bonnes pages`() {
        val licenses = mutableListOf<LicenseText>()
        val opened = CopyOnWriteArrayList<String>()
        val handler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        val viewModel = UpdateViewModel(
            UpdateManager(Memory(), UpdateFetcher { "{}" }, scope = CoroutineScope(Dispatchers.Unconfined)),
            AndroidUpdateInstaller(RuntimeEnvironment.getApplication(), OkHttpClient(), Dispatchers.Unconfined)
        )

        screen.show {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                AboutScreen({}, {}, licenses::add, viewModel = viewModel)
            }
        }
        screen.scrollTo("Confidentialité")
        screen.tap("Confidentialité")
        screen.scrollTo("Code source")
        screen.tap("Code source")
        screen.scrollTo("Licence AGPL-3.0")
        screen.tap("Licence AGPL-3.0")
        screen.scrollTo("BSD-2-Clause")
        screen.tap("BSD-2-Clause")

        assertEquals(
            listOf(
                "https://beefapp.pages.dev/confidentialite/",
                "https://github.com/YonniVerse/beef"
            ),
            opened
        )
        assertEquals(listOf(LicenseText.BEEF, LicenseText.MAPLIBRE), licenses)
    }
}

private class Memory : UpdateMemory {
    override val lastCheckedAt = 0L
    override val cachedManifest: String? = null
    override val dismissedVersionCode: Int? = null
    override val newsSeenVersionCode: Int? = null

    override fun markChecked(at: Long) = Unit
    override fun saveManifest(raw: String) = Unit
    override fun dismiss(versionCode: Int) = Unit
    override fun markNewsSeen(versionCode: Int) = Unit
}
