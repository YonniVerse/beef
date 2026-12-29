package mg.beef.app.feature.update

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import mg.beef.app.feature.update.data.ApkDownload
import mg.beef.app.feature.update.data.ApkDownloadRequest
import mg.beef.app.feature.update.data.ApkDownloader
import mg.beef.app.feature.update.data.UpdateFetcher
import mg.beef.app.feature.update.data.UpdateManager
import mg.beef.app.feature.update.data.UpdateMemory
import mg.beef.app.feature.update.data.apkUrl
import mg.beef.app.feature.update.domain.ApkMetadata
import mg.beef.app.feature.update.domain.UpdateDecision
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RAW = """
    {"minimumVersionCode":1,"releases":[{"version":"1.1.0","versionCode":2,"date":"2026-12-30","changes":["Nouveauté"]}]}
"""

class UpdateManagerTest {
    @Test
    fun `plus tard masque la version`() = runTest {
        val memory = FakeUpdateMemory()
        val manager = manager(memory, UpdateFetcher { RAW })

        manager.checkNow()
        advanceUntilIdle()
        val release = (manager.state.value.decision as UpdateDecision.Available).release
        manager.dismiss(release.versionCode)

        assertEquals(null, manager.state.value.decisionToShow)
    }

    @Test
    fun `un fichier illisible ne remplace pas le dernier et ne montre rien`() = runTest {
        val memory = FakeUpdateMemory()
        val manager = manager(memory, UpdateFetcher { "{" })

        manager.checkNow()
        advanceUntilIdle()

        assertNull(manager.state.value.decision)
        assertNull(memory.cachedManifest)
    }

    @Test
    fun `les nouveautes de la version installee ne se montrent qu une fois`() = runTest {
        val memory = FakeUpdateMemory().apply { cachedManifest = RAW }
        val installed = { UpdateManager(memory, UpdateFetcher { RAW }, installedVersionCode = 2) }

        assertEquals("1.1.0", installed().state.value.newsToShow?.version)
        installed().markNewsSeen()

        assertNull(installed().state.value.newsToShow)
    }

    @Test
    fun `une premiere installation ne montre pas de nouveautes`() {
        val memory = FakeUpdateMemory().apply { cachedManifest = RAW }
        val manager =
            UpdateManager(memory, UpdateFetcher { RAW }, installedVersionCode = 2, hasInstalledUpdate = { false })

        assertNull(manager.state.value.newsToShow)
    }

    @Test
    fun `sans reseau la mise a jour connue reste proposee et la verification reste due`() = runTest {
        val memory = FakeUpdateMemory().apply { cachedManifest = RAW }
        val manager = manager(memory, UpdateFetcher { throw IOException("hors ligne") })

        manager.checkIfDue()
        manager.checkNow()
        advanceUntilIdle()

        assertTrue(manager.state.value.decisionToShow is UpdateDecision.Available)
        assertFalse(manager.state.value.checkFailed)
        assertEquals(0L, memory.lastCheckedAt)

        manager.checkNow(isManual = true)
        assertTrue(manager.state.value.checkFailed)
    }

    @Test
    fun `une coupure pendant le telechargement est refusee`() = runTest {
        val server = MockWebServer()
        server.enqueue(MockResponse.Builder().body("court").setHeader("Content-Length", "20").build())
        server.start()
        val file = File.createTempFile("beef-update-test-", ".apk")
        try {
            val result = ApkDownloader(okhttp3.OkHttpClient(), Dispatchers.IO).download(
                ApkDownloadRequest(
                    url = server.url("/beef.apk").toString(),
                    destination = file,
                    expectedPackage = "mg.beef.app",
                    expectedVersionCode = 2
                ) { ApkMetadata("mg.beef.app", 2) }
            )

            assertEquals(ApkDownload.Unavailable, result)
        } finally {
            file.delete()
            server.close()
        }
    }

    @Test
    fun `la verification attend 5 heures avant de relancer`() = runTest {
        val fiveHours = 5L * 60L * 60L * 1000L
        var currentTime = fiveHours * 2
        var fetches = 0
        val memory = FakeUpdateMemory().apply { lastCheckedAt = currentTime }
        val manager = UpdateManager(
            memory,
            UpdateFetcher {
                fetches++
                RAW
            },
            now = { currentTime },
            installedVersionCode = 1,
            scope = CoroutineScope(Dispatchers.Unconfined)
        )

        currentTime += fiveHours - 1L
        manager.checkIfDue()
        assertEquals(0, fetches)

        currentTime += 1L
        manager.checkIfDue()
        assertEquals(1, fetches)
    }

    @Test
    fun `l URL APK est produite a partir de la version valide`() {
        assertEquals(
            "https://github.com/YonniVerse/beef/releases/download/v1.1.0/beef.apk",
            apkUrl("1.1.0")
        )
        assertNull(apkUrl("1.1"))
    }
}

private fun manager(
    memory: FakeUpdateMemory,
    fetcher: UpdateFetcher,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Unconfined)
) = UpdateManager(
    memory,
    fetcher,
    now = { 1000L },
    installedVersionCode = 1,
    scope = scope
)

private class FakeUpdateMemory : UpdateMemory {
    override var lastCheckedAt: Long = 0
    override var cachedManifest: String? = null
    override var dismissedVersionCode: Int? = null
    override var newsSeenVersionCode: Int? = null

    override fun markChecked(at: Long) {
        lastCheckedAt = at
    }

    override fun saveManifest(raw: String) {
        cachedManifest = raw
    }

    override fun dismiss(versionCode: Int) {
        dismissedVersionCode = versionCode
    }
    override fun markNewsSeen(versionCode: Int) {
        newsSeenVersionCode = versionCode
    }
}
