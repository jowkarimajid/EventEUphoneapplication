package online.eventeu.app.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import online.eventeu.app.data.api.ApiJson
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** The signed-in session. Email stays private to the account owner and is never shown publicly. */
@Serializable
data class Session(
    val userId: String,
    val email: String,
    val displayName: String,
    val accessToken: String,
    val accessExpiresAtMillis: Long,
    val refreshToken: String,
)

/** Encrypts small secrets at rest. */
interface SecretBox {
    fun seal(plain: ByteArray): ByteArray
    fun open(sealed: ByteArray): ByteArray
}

/** AES-GCM with a non-exportable key in the Android Keystore. */
class KeystoreSecretBox(private val alias: String = "eventeu_session_key") : SecretBox {
    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(alias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return gen.generateKey()
    }

    override fun seal(plain: ByteArray): ByteArray {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val iv = c.iv
        return byteArrayOf(iv.size.toByte()) + iv + c.doFinal(plain)
    }

    override fun open(sealed: ByteArray): ByteArray {
        val ivLen = sealed[0].toInt()
        val iv = sealed.copyOfRange(1, 1 + ivLen)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        return c.doFinal(sealed.copyOfRange(1 + ivLen, sealed.size))
    }
}

/**
 * Holds the current session in memory and persists it encrypted in app-private storage
 * (excluded from backups). Reads are synchronous so the HTTP interceptor can use them.
 */
class SessionStore(private val file: File, private val box: SecretBox) {
    constructor(context: Context) : this(File(context.noBackupFilesDir, "session.bin"), KeystoreSecretBox())

    /** Why a stored session could not be read; the person has to sign in again. */
    var loadFailure: Throwable? = null
        private set

    private val state = MutableStateFlow(load())
    val session: StateFlow<Session?> = state.asStateFlow()
    val current: Session? get() = state.value

    private fun load(): Session? = runCatching {
        if (!file.exists()) return null
        val plain = box.open(Base64.decode(file.readBytes(), Base64.NO_WRAP))
        ApiJson.decodeFromString(Session.serializer(), plain.decodeToString())
    }.getOrElse {
        loadFailure = it
        file.delete()
        null
    }

    @Synchronized
    fun save(session: Session) {
        val sealed = box.seal(ApiJson.encodeToString(Session.serializer(), session).encodeToByteArray())
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeBytes(Base64.encode(sealed, Base64.NO_WRAP))
        tmp.renameTo(file)
        state.value = session
    }

    @Synchronized
    fun clear() {
        file.delete()
        state.value = null
    }

    /** Told why, when the server ended the session (not when the person signed out). */
    @Volatile var onRejected: (Throwable) -> Unit = {}

    fun reject(reason: Throwable) {
        clear()
        onRejected(reason)
    }
}
