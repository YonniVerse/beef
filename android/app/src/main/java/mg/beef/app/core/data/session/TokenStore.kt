package mg.beef.app.core.data.session

import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface TokenCipher {
    fun encrypt(plain: ByteArray): ByteArray

    /** Échoue avec une [GeneralSecurityException] si la clé a changé ou disparu. */
    fun decrypt(encrypted: ByteArray): ByteArray
}

/** Jeton de session, chiffré dans [file]. Un jeton illisible est traité comme absent : on se reconnecte. */
class TokenStore(file: File, private val cipher: TokenCipher, private val ioDispatcher: CoroutineDispatcher) {
    private class Loaded(val token: String?)

    private val file = AtomicFile(file)
    private val access = Mutex()
    private val loaded = MutableStateFlow<Loaded?>(null)

    val token: Flow<String?> = flow {
        current()
        emitAll(loaded.filterNotNull().map { it.token })
    }

    suspend fun current(): String? = access.withLock { load() }

    suspend fun save(token: String) = access.withLock {
        withContext(ioDispatcher) { write(cipher.encrypt(token.encodeToByteArray())) }
        loaded.value = Loaded(token)
    }

    /** N'oublie que ce jeton : un refus tardif ne doit pas fermer une session rouverte entre-temps. */
    suspend fun forget(token: String) = access.withLock {
        if (load() == token) {
            withContext(ioDispatcher) { file.delete() }
            loaded.value = Loaded(null)
        }
    }

    private suspend fun load(): String? {
        val known = loaded.value ?: Loaded(withContext(ioDispatcher) { read() }).also { loaded.value = it }
        return known.token
    }

    private fun read(): String? = try {
        cipher.decrypt(file.readFully()).decodeToString()
    } catch (_: IOException) {
        null
    } catch (_: GeneralSecurityException) {
        null
    }

    private fun write(encrypted: ByteArray) {
        val stream = file.startWrite()
        try {
            stream.write(encrypted)
            file.finishWrite(stream)
        } catch (failure: IOException) {
            file.failWrite(stream)
            throw failure
        }
    }
}
