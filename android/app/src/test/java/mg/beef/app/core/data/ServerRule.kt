package mg.beef.app.core.data

import android.content.Context
import androidx.room.Room
import java.io.File
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import mg.beef.app.core.data.api.BeefApi
import mg.beef.app.core.data.database.BeefDatabase
import mg.beef.app.core.data.session.TokenCipher
import mg.beef.app.core.data.session.TokenStore
import mg.beef.app.core.sync.SyncScheduler
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.rules.ExternalResource
import org.junit.rules.TemporaryFolder
import org.robolectric.RuntimeEnvironment

/** Un serveur simulé et un téléphone vide : base en mémoire, jeton dans un dossier temporaire. */
class ServerRule : ExternalResource() {
    private val folder = TemporaryFolder()
    val server = MockWebServer()
    val scheduler = CountingScheduler()
    lateinit var database: BeefDatabase
        private set
    lateinit var tokens: TokenStore
        private set
    lateinit var api: BeefApi
        private set

    override fun before() {
        folder.create()
        server.start()
        val context: Context = RuntimeEnvironment.getApplication()
        database = Room.inMemoryDatabaseBuilder(context, BeefDatabase::class.java).build()
        tokens = TokenStore(File(folder.root, "session"), ReversingCipher, Dispatchers.IO)
        val client = OkHttpClient.Builder().readTimeout(1, TimeUnit.SECONDS).build()
        api = BeefApi(server.url("/api/v1/").toString(), client, tokens, Dispatchers.IO)
    }

    override fun after() {
        database.close()
        server.close()
        folder.delete()
    }

    fun answer(code: Int, body: String = "", vararg headers: Pair<String, String>) {
        val response = MockResponse.Builder().code(code).body(body)
        headers.forEach { (name, value) -> response.addHeader(name, value) }
        server.enqueue(response.build())
    }

    /** « POST /places », dans l'ordre d'arrivée. */
    fun receivedRequests(): List<String> = generateSequence { server.takeRequest(0, TimeUnit.SECONDS) }
        .map { "${it.method} ${it.url.encodedPath.removePrefix("/api/v1")}" }.toList()
}

class CountingScheduler : SyncScheduler {
    var requestCount = 0

    override fun request() {
        requestCount++
    }

    override fun cancel() = Unit
}

/** Le Keystore n'existe pas hors d'un téléphone. */
object ReversingCipher : TokenCipher {
    override fun encrypt(plain: ByteArray) = plain.reversedArray()

    override fun decrypt(encrypted: ByteArray) = encrypted.reversedArray()
}
