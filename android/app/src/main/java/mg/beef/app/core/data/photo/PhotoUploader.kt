package mg.beef.app.core.data.photo

import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import mg.beef.app.core.data.api.ApiResult
import mg.beef.app.core.data.api.BeefJson
import mg.beef.app.core.data.api.Outage
import mg.beef.app.core.data.api.UploadReceipt
import mg.beef.app.core.data.api.UploadTicket
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.Response
import okhttp3.coroutines.executeAsync

const val UPLOAD_REFUSED = "upload_refused"
private const val FIRST_CLIENT_ERROR = 400
private const val FIRST_SERVER_ERROR = 500
private val BusyCodes = setOf(408, 420, 429)

/** Envoi direct à Cloudinary : ni notre serveur ni le jeton de session n'y passent. */
class PhotoUploader(private val client: OkHttpClient, private val ioDispatcher: CoroutineDispatcher) {
    suspend fun upload(ticket: UploadTicket, photo: File): ApiResult<UploadReceipt> = withContext(ioDispatcher) {
        val form = MultipartBody.Builder().setType(MultipartBody.FORM)
        ticket.fields.forEach { (name, value) -> form.addFormDataPart(name, value) }
        form.addFormDataPart("file", "photo.jpg", photo.asRequestBody("image/jpeg".toMediaType()))
        try {
            val request = Request.Builder().url(ticket.uploadUrl).post(form.build()).build()
            client.newCall(request).executeAsync().use { it.toResult() }
        } catch (_: IOException) {
            ApiResult.Unavailable(Outage.OFFLINE)
        } catch (_: SerializationException) {
            ApiResult.Unavailable(Outage.SERVER)
        }
    }

    private fun Response.toResult(): ApiResult<UploadReceipt> = when {
        isSuccessful -> ApiResult.Success(BeefJson.decodeFromString(body.string()))
        code in BusyCodes || code >= FIRST_SERVER_ERROR -> ApiResult.Unavailable(Outage.SERVER)
        code >= FIRST_CLIENT_ERROR -> ApiResult.Refused(UPLOAD_REFUSED)
        else -> ApiResult.Unavailable(Outage.SERVER)
    }
}
