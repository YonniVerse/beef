package mg.beef.app.core.data

import android.app.Application
import java.io.File
import java.security.GeneralSecurityException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mg.beef.app.core.data.session.TokenCipher
import mg.beef.app.core.data.session.TokenStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [36])
class TokenStoreTest {
    @get:Rule
    val folder = TemporaryFolder()
    private val file by lazy { File(folder.root, "session") }

    private fun open(cipher: TokenCipher = ReversingCipher) = TokenStore(file, cipher, Dispatchers.IO)

    @Test
    fun `le jeton survit à la fermeture de l'app et n'est pas écrit en clair`() = runBlocking {
        open().save("secret")

        assertEquals("secret", open().current())
        assertFalse("secret" in file.readText())
    }

    @Test
    fun `une clé perdue demande une nouvelle connexion au lieu d'échouer`() = runBlocking {
        open().save("secret")
        val lostKey = object : TokenCipher by ReversingCipher {
            override fun decrypt(encrypted: ByteArray) = throw GeneralSecurityException()
        }

        assertNull(open(lostKey).current())
    }

    @Test
    fun `le refus d'un ancien jeton ne ferme pas la nouvelle session`() = runBlocking {
        val store = open()
        store.save("nouveau")

        store.forget("ancien")

        assertEquals("nouveau", store.current())
    }
}
