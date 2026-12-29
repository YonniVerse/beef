package mg.beef.app.feature.update.data

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import mg.beef.app.feature.update.domain.ApkMetadata
import mg.beef.app.feature.update.domain.ApkValidation
import mg.beef.app.feature.update.domain.validateApk
import mg.beef.app.feature.update.domain.versionPattern
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.coroutines.executeAsync

private const val VERSIONS_URL = "https://yonniverse.github.io/beef/versions.json"
private const val REPOSITORY = "https://github.com/YonniVerse/beef/releases/download/v"
fun interface UpdateFetcher {
    suspend fun fetch(): String
}

class HttpUpdateFetcher(
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher,
    private val isOnline: () -> Boolean = { true }
) : UpdateFetcher {
    override suspend fun fetch(): String = withContext(ioDispatcher) {
        if (!isOnline()) throw IOException("réseau indisponible")
        val request = Request.Builder().url(VERSIONS_URL).get().build()
        client.newCall(request).executeAsync().use { response ->
            if (!response.isSuccessful) throw IOException("versions.json indisponible")
            response.body.string()
        }
    }
}

fun apkUrl(version: String): String? = version.takeIf { it.matches(versionPattern) }?.let { "$REPOSITORY$it/beef.apk" }

sealed interface ApkDownload {
    data object Ready : ApkDownload
    data object Unavailable : ApkDownload
    data object WrongPackage : ApkDownload
    data object WrongVersionCode : ApkDownload
}

data class ApkDownloadRequest(
    val url: String,
    val destination: File,
    val expectedPackage: String,
    val expectedVersionCode: Int,
    val readMetadata: (File) -> ApkMetadata?
)

internal class ApkDownloader(private val client: OkHttpClient, private val ioDispatcher: CoroutineDispatcher) {
    suspend fun download(
        request: ApkDownloadRequest,
        onProgress: (received: Long, total: Long) -> Unit = { _, _ -> }
    ): ApkDownload = withContext(ioDispatcher) {
        try {
            val httpRequest = Request.Builder().url(request.url).get().build()
            client.newCall(httpRequest).executeAsync().use { response ->
                if (!response.isSuccessful) return@withContext ApkDownload.Unavailable
                val body = response.body
                val expectedLength = body.contentLength()
                body.byteStream().use { input ->
                    request.destination.outputStream().use { output ->
                        input.copyFully(output, expectedLength, onProgress)
                    }
                }
            }
            when (val metadata = request.readMetadata(request.destination)) {
                null -> ApkDownload.Unavailable

                else -> when (validateApk(metadata, request.expectedPackage, request.expectedVersionCode)) {
                    ApkValidation.Valid -> ApkDownload.Ready
                    ApkValidation.WrongPackage -> ApkDownload.WrongPackage
                    ApkValidation.WrongVersionCode -> ApkDownload.WrongVersionCode
                }
            }
        } catch (_: IOException) {
            ApkDownload.Unavailable
        }
    }
}

private fun InputStream.copyFully(
    output: OutputStream,
    expectedLength: Long,
    onProgress: (received: Long, total: Long) -> Unit
) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copied = 0L
    while (true) {
        val read = read(buffer)
        if (read < 0) break
        output.write(buffer, 0, read)
        copied += read
        onProgress(copied, expectedLength)
    }
    if (expectedLength >= 0 && copied != expectedLength) throw IOException("téléchargement interrompu")
}
