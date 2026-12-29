package mg.beef.app.feature.update.data

import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mg.beef.app.BuildConfig
import mg.beef.app.feature.update.domain.ManifestRead
import mg.beef.app.feature.update.domain.Release
import mg.beef.app.feature.update.domain.UpdateDecision
import mg.beef.app.feature.update.domain.decide
import mg.beef.app.feature.update.domain.isVisible
import mg.beef.app.feature.update.domain.readManifest

private const val CHECK_INTERVAL_MILLIS = 5L * 60L * 60L * 1000L

data class UpdateState(
    val decision: UpdateDecision? = null,
    val releases: List<Release> = emptyList(),
    val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    val deferredVersionCode: Int? = null,
    val isChecking: Boolean = false,
    val hasUnseenNews: Boolean = false,
    val checkFailed: Boolean = false
) {
    val installedRelease: Release? get() = releases.firstOrNull { it.versionCode == installedVersionCode }
    val newsToShow: Release? get() = installedRelease?.takeIf { hasUnseenNews }
    val decisionToShow: UpdateDecision? get() = decision?.takeIf { it.isVisible(deferredVersionCode) }
}

class UpdateManager(
    private val memory: UpdateMemory,
    private val fetcher: UpdateFetcher,
    private val now: () -> Long = System::currentTimeMillis,
    private val installedVersionCode: Int = BuildConfig.VERSION_CODE,
    private val hasInstalledUpdate: () -> Boolean = { true },
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {
    private val mutableState = MutableStateFlow(initialState())
    val state: StateFlow<UpdateState> = mutableState.asStateFlow()

    private fun initialState(): UpdateState = stateFrom(memory.cachedManifest?.let(::readManifest))

    private fun stateFrom(read: ManifestRead?): UpdateState {
        val manifest = (read as? ManifestRead.Success)?.manifest
        return UpdateState(
            decision = manifest?.decide(installedVersionCode),
            releases = manifest?.releases.orEmpty(),
            installedVersionCode = installedVersionCode,
            deferredVersionCode = memory.dismissedVersionCode,
            hasUnseenNews = hasInstalledUpdate() && memory.newsSeenVersionCode != installedVersionCode
        )
    }

    fun checkIfDue() {
        if (now() - memory.lastCheckedAt < CHECK_INTERVAL_MILLIS) return
        checkNow()
    }

    fun checkNow(isManual: Boolean = false) {
        if (mutableState.value.isChecking) return
        mutableState.value = mutableState.value.copy(isChecking = true, checkFailed = false)
        scope.launch {
            val raw = try {
                fetcher.fetch()
            } catch (_: IOException) {
                null
            }
            val parsed = raw?.let(::readManifest)
            val updated = if (parsed is ManifestRead.Success && raw != null) {
                memory.saveManifest(raw)
                memory.markChecked(now())
                stateFrom(parsed).copy(hasUnseenNews = state.value.hasUnseenNews)
            } else {
                state.value.copy(isChecking = false, checkFailed = isManual)
            }
            mutableState.value = updated.copy(isChecking = false)
        }
    }

    fun dismiss(versionCode: Int) {
        memory.dismiss(versionCode)
        mutableState.value = mutableState.value.copy(deferredVersionCode = versionCode)
    }

    fun markNewsSeen() {
        memory.markNewsSeen(installedVersionCode)
        mutableState.value = mutableState.value.copy(hasUnseenNews = false)
    }
}
