package mg.beef.app.feature.update

import android.app.Application
import android.content.Intent
import android.content.pm.PackageInstaller
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import mg.beef.app.feature.update.data.AndroidUpdateInstaller
import mg.beef.app.feature.update.data.InstallError
import mg.beef.app.feature.update.data.InstallPhase
import mg.beef.app.feature.update.domain.Release
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidUpdateInstallerTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val release = Release("1.1.0", 2, "2026-12-30", listOf("Nouveauté"))

    // Le téléchargement reste en attente : seules les réponses d'Android sont jouées.
    private val installer = AndroidUpdateInstaller(
        application,
        OkHttpClient(),
        Dispatchers.Unconfined,
        CoroutineScope(StandardTestDispatcher())
    ).apply { install(release) }

    @Test
    fun `la question d Android s ouvre puis se rouvre si on y revient`() {
        val question = Intent("question")

        installer.onInstallResult(PackageInstaller.STATUS_PENDING_USER_ACTION, question)
        assertEquals("question", shadowOf(application).nextStartedActivity.action)
        installer.install(release)

        assertEquals("question", shadowOf(application).nextStartedActivity.action)
        assertEquals(InstallPhase.AwaitingUser, installer.state.value.phase)
    }

    @Test
    fun `un refus remet le bouton de depart sans erreur`() {
        installer.onInstallResult(PackageInstaller.STATUS_PENDING_USER_ACTION, Intent("question"))
        installer.onInstallResult(PackageInstaller.STATUS_FAILURE_ABORTED)

        assertEquals(InstallPhase.Idle, installer.state.value.phase)
    }

    @Test
    fun `une autre signature s explique et permet de reessayer`() {
        installer.onInstallResult(PackageInstaller.STATUS_FAILURE_CONFLICT)
        assertEquals(InstallPhase.Failed(InstallError.SIGNATURE), installer.state.value.phase)

        installer.install(release)

        assertTrue(installer.state.value.isDownloading)
    }
}
