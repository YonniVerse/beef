package mg.beef.app.feature.update

import mg.beef.app.feature.update.domain.ApkMetadata
import mg.beef.app.feature.update.domain.ApkValidation
import mg.beef.app.feature.update.domain.ManifestRead
import mg.beef.app.feature.update.domain.UpdateDecision
import mg.beef.app.feature.update.domain.decide
import mg.beef.app.feature.update.domain.isVisible
import mg.beef.app.feature.update.domain.readManifest
import mg.beef.app.feature.update.domain.validateApk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val MANIFEST = """
    {
      "minimumVersionCode": 1,
      "releases": [
        {"version":"1.1.0","versionCode":2,"date":"2026-12-30","changes":["Première nouveauté","Deuxième nouveauté"]},
        {"version":"1.0.0","versionCode":1,"date":"2026-12-29","changes":["Version initiale"]}
      ]
    }
"""

class UpdateTest {
    @Test
    fun `la comparaison distingue la version disponible et la version minimale`() {
        val manifest = (readManifest(MANIFEST) as ManifestRead.Success).manifest

        assertEquals(UpdateDecision.Available(manifest.releases[0]), manifest.decide(1))
        assertEquals(UpdateDecision.Minimum(manifest.releases[0]), manifest.decide(0))
        assertEquals(UpdateDecision.UpToDate, manifest.decide(2))
    }

    @Test
    fun `un JSON illisible ou une version mal formee est ignore`() {
        assertEquals(ManifestRead.Invalid, readManifest("pas du JSON"))
        assertEquals(ManifestRead.Invalid, readManifest(MANIFEST.replace("1.1.0", "1.1")))
        assertEquals(ManifestRead.Invalid, readManifest(MANIFEST.replace("Deuxième nouveauté", " ")))
    }

    @Test
    fun `une version repoussée reste masquée mais une nouvelle réapparait`() {
        val release = (readManifest(MANIFEST) as ManifestRead.Success).manifest.releases[0]
        assertFalse(UpdateDecision.Available(release).isVisible(release.versionCode))
        assertTrue(UpdateDecision.Available(release).isVisible(release.versionCode - 1))
    }

    @Test
    fun `un APK qui ne correspond pas au paquet ou a la version est refuse`() {
        assertEquals(
            ApkValidation.WrongPackage,
            validateApk(ApkMetadata("autre.paquet", 2), "mg.beef.app", 2)
        )
        assertEquals(
            ApkValidation.WrongVersionCode,
            validateApk(ApkMetadata("mg.beef.app", 3), "mg.beef.app", 2)
        )
        assertEquals(
            ApkValidation.Valid,
            validateApk(ApkMetadata("mg.beef.app", 2), "mg.beef.app", 2)
        )
    }
}
