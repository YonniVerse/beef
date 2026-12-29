package mg.beef.app.feature.update.data

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mg.beef.app.feature.update.domain.ApkMetadata
import mg.beef.app.feature.update.domain.Release
import okhttp3.OkHttpClient

private const val PERCENT_MAX = 100

enum class InstallError { DOWNLOAD, WRONG_PACKAGE, WRONG_VERSION, SIGNATURE, STORAGE, BLOCKED, OTHER }

sealed interface InstallPhase {
    data object Idle : InstallPhase
    data class Downloading(val percent: Int?) : InstallPhase

    /** La question d'Android est posée : on peut la rouvrir si la personne a quitté l'app entre-temps. */
    data object AwaitingUser : InstallPhase
    data object Succeeded : InstallPhase
    data class Failed(val error: InstallError) : InstallPhase
}

data class InstallState(val release: Release? = null, val phase: InstallPhase = InstallPhase.Idle) {
    val isDownloading: Boolean get() = phase is InstallPhase.Downloading
    val percent: Int? get() = (phase as? InstallPhase.Downloading)?.percent
}

private fun percent(received: Long, total: Long): Int? =
    total.takeIf { it > 0 }?.let { (received * PERCENT_MAX / it).toInt().coerceIn(0, PERCENT_MAX) }

class AndroidUpdateInstaller(
    private val context: Context,
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + ioDispatcher)
) {
    private val mutableState = MutableStateFlow(InstallState())
    private var confirmation: Intent? = null
    val state: StateFlow<InstallState> = mutableState.asStateFlow()

    init {
        context.cacheDir.listFiles()
            ?.filter { it.name.startsWith("beef-update-") && it.name.endsWith(".apk") }
            ?.forEach(File::delete)
    }

    fun install(release: Release) {
        val current = mutableState.value
        if (current.isDownloading) return
        if (current.phase == InstallPhase.AwaitingUser && confirmation != null) return openConfirmation()
        mutableState.value = InstallState(release, InstallPhase.Downloading(percent = null))
        scope.launch { downloadAndCommit(release) }
    }

    /** [question] ouvre la confirmation d'Android, quand il la demande. */
    fun onInstallResult(status: Int, question: Intent? = null) {
        val release = mutableState.value.release ?: return
        confirmation = question
        mutableState.value = when (status) {
            PackageInstaller.STATUS_SUCCESS -> InstallState(release, InstallPhase.Succeeded)
            PackageInstaller.STATUS_PENDING_USER_ACTION -> InstallState(release, InstallPhase.AwaitingUser)
            PackageInstaller.STATUS_FAILURE_ABORTED -> InstallState()
            PackageInstaller.STATUS_FAILURE_CONFLICT -> failed(release, InstallError.SIGNATURE)
            PackageInstaller.STATUS_FAILURE_STORAGE -> failed(release, InstallError.STORAGE)
            PackageInstaller.STATUS_FAILURE_BLOCKED -> failed(release, InstallError.BLOCKED)
            else -> failed(release, InstallError.OTHER)
        }
        openConfirmation()
    }

    private fun openConfirmation() {
        confirmation?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    private suspend fun downloadAndCommit(release: Release) {
        val url = apkUrl(release.version)
        val destination = url?.let { File.createTempFile("beef-update-", ".apk", context.cacheDir) }
        if (url == null || destination == null) {
            mutableState.value = failed(release, InstallError.DOWNLOAD)
            return
        }
        try {
            val result = ApkDownloader(client, ioDispatcher).download(
                ApkDownloadRequest(url, destination, context.packageName, release.versionCode, ::archiveMetadata),
                onProgress = { received, total ->
                    mutableState.value = InstallState(release, InstallPhase.Downloading(percent(received, total)))
                }
            )
            if (result != ApkDownload.Ready) {
                mutableState.value = failed(release, result.toInstallError())
            } else if (!commit(destination)) {
                // Réussi, c'est la réponse d'Android qui change l'état : l'écrire ici pourrait l'effacer.
                mutableState.value = failed(release, InstallError.OTHER)
            }
        } catch (_: IOException) {
            mutableState.value = failed(release, InstallError.OTHER)
        } catch (_: SecurityException) {
            mutableState.value = failed(release, InstallError.OTHER)
        } finally {
            destination.delete()
        }
    }

    private fun commit(file: File): Boolean {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
            .apply { setAppPackageName(context.packageName) }
        var sessionId: Int? = null
        return try {
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session -> commitSession(session, file, sessionId) }
            true
        } catch (_: IOException) {
            sessionId?.let(installer::abandonSession)
            false
        } catch (_: SecurityException) {
            sessionId?.let(installer::abandonSession)
            false
        }
    }

    private fun commitSession(session: PackageInstaller.Session, file: File, sessionId: Int) {
        file.inputStream().use { input ->
            session.openWrite("base.apk", 0, file.length()).use { output ->
                input.copyTo(output)
                session.fsync(output)
            }
        }
        session.commit(installPendingIntent(sessionId).intentSender)
    }

    private fun installPendingIntent(sessionId: Int): PendingIntent {
        val intent = Intent(context, UpdateInstallReceiver::class.java)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getBroadcast(context, sessionId, intent, flags)
    }

    private fun archiveMetadata(file: File): ApkMetadata? {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageArchiveInfo(file.path, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageArchiveInfo(file.path, 0)
        } ?: return null
        val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return ApkMetadata(info.packageName, versionCode.toInt())
    }
}

private fun ApkDownload.toInstallError(): InstallError = when (this) {
    ApkDownload.Unavailable -> InstallError.DOWNLOAD
    ApkDownload.WrongPackage -> InstallError.WRONG_PACKAGE
    ApkDownload.WrongVersionCode -> InstallError.WRONG_VERSION
    ApkDownload.Ready -> InstallError.OTHER
}

private fun failed(release: Release, error: InstallError) = InstallState(release, InstallPhase.Failed(error))
