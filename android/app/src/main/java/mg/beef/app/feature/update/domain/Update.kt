package mg.beef.app.feature.update.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

val versionPattern = Regex("^\\d+\\.\\d+\\.\\d+$")
private val DatePattern = Regex("^\\d{4}-\\d{2}-\\d{2}$")

@Serializable
data class Release(val version: String, val versionCode: Int, val date: String, val changes: List<String>)

@Serializable
data class ReleaseManifest(val minimumVersionCode: Int, val releases: List<Release>)

sealed interface ManifestRead {
    data class Success(val manifest: ReleaseManifest) : ManifestRead
    data object Invalid : ManifestRead
}

fun readManifest(raw: String, json: Json = Json { ignoreUnknownKeys = true }): ManifestRead = try {
    val manifest = json.decodeFromString<ReleaseManifest>(raw)
    if (manifest.isValid()) ManifestRead.Success(manifest) else ManifestRead.Invalid
} catch (_: SerializationException) {
    ManifestRead.Invalid
}

private fun ReleaseManifest.isValid(): Boolean =
    minimumVersionCode > 0 && releases.isNotEmpty() && releases.zipWithNext().all { (newer, older) ->
        newer.versionCode > older.versionCode
    } && releases.all { release ->
        release.version.matches(versionPattern) &&
            release.versionCode > 0 &&
            release.date.matches(DatePattern) &&
            release.changes.isNotEmpty() &&
            release.changes.all(String::isNotBlank)
    }

sealed interface UpdateDecision {
    data object UpToDate : UpdateDecision
    data class Available(val release: Release) : UpdateDecision
    data class Minimum(val release: Release?) : UpdateDecision
}

fun ReleaseManifest.decide(installedVersionCode: Int): UpdateDecision {
    if (installedVersionCode < minimumVersionCode) return UpdateDecision.Minimum(releases.firstOrNull())
    return releases.firstOrNull { it.versionCode > installedVersionCode }
        ?.let(UpdateDecision::Available)
        ?: UpdateDecision.UpToDate
}

data class ApkMetadata(val packageName: String, val versionCode: Int)

sealed interface ApkValidation {
    data object Valid : ApkValidation
    data object WrongPackage : ApkValidation
    data object WrongVersionCode : ApkValidation
}

fun validateApk(metadata: ApkMetadata, expectedPackage: String, expectedVersionCode: Int): ApkValidation = when {
    metadata.packageName != expectedPackage -> ApkValidation.WrongPackage
    metadata.versionCode != expectedVersionCode -> ApkValidation.WrongVersionCode
    else -> ApkValidation.Valid
}

fun UpdateDecision.isVisible(deferredVersionCode: Int?): Boolean = when (this) {
    is UpdateDecision.Available -> release.versionCode != deferredVersionCode
    is UpdateDecision.Minimum -> true
    UpdateDecision.UpToDate -> false
}
