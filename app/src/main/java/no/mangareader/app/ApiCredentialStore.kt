package no.mangareader.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

// Deliberately not a data class: the default string representation must not print a secret.
internal class SavedApiCredential(val key: String, val contact: String)
internal sealed interface CredentialLoad {
    data object Missing : CredentialLoad
    data object Unavailable : CredentialLoad
    class Available(val credential: SavedApiCredential) : CredentialLoad
}

/** Device-local encrypted storage. Never writes plaintext or falls back to insecure storage. */
internal class ApiCredentialStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("reader_credentials", Context.MODE_PRIVATE)
    private companion object {
        const val ALIAS = "no.mangareader.app.api_credentials.v1"
        const val BLOB = "encrypted_credential_v1"
        val lock = Any()
    }
    private fun keyStore(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun secret(create: Boolean): SecretKey? {
        val store = keyStore()
        val existing = store.getKey(ALIAS, null)
        if (existing != null) return existing as? SecretKey ?: error("Invalid credential key.")
        if (!create) return null
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setKeySize(256)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setRandomizedEncryptionRequired(true)
            // Restore automatically; the separate optional app lock gates cold-start access.
            .setUserAuthenticationRequired(false)
            .build())
        return generator.generateKey()
    }

    suspend fun load(): CredentialLoad = withContext(Dispatchers.IO) {
        synchronized(lock) {
            try {
                val blob = prefs.getString(BLOB, null)
                if (blob == null) CredentialLoad.Missing
                else {
                    val key = secret(create = false)
                    if (key == null) CredentialLoad.Unavailable
                    else {
                        val clear = CredentialCipher.decrypt(key, blob)
                        try {
                            val json = JSONObject(clear.toString(Charsets.UTF_8))
                            val savedKey = json.getString("key")
                            val contact = json.optString("contact", "")
                            if (!validApiKey(savedKey) || contact.length > 160) CredentialLoad.Unavailable
                            else CredentialLoad.Available(SavedApiCredential(savedKey, contact))
                        } finally {
                            clear.fill(0)
                        }
                    }
                }
            } catch (_: Exception) {
                // Do not emit exceptions or credential content into logs.
                CredentialLoad.Unavailable
            }
        }
    }

    suspend fun save(key: String, contact: String): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            if (!validApiKey(key)) false
            else {
                val safeContact = contact.trim().filter { it.code in 32..126 }.take(160)
                var clear: ByteArray? = null
                try {
                    val payload = JSONObject().put("key", key).put("contact", safeContact).toString()
                        .toByteArray(Charsets.UTF_8)
                    clear = payload
                    val encrypted = CredentialCipher.encrypt(
                        secret(create = true) ?: error("Credential key unavailable."), payload)
                    // Confirm the ciphertext is committed before reporting a successful save.
                    prefs.edit().putString(BLOB, encrypted).commit()
                } catch (_: Exception) {
                    false
                } finally {
                    clear?.fill(0)
                }
            }
        }
    }

    /** Remove both the encrypted payload and its Keystore key. Attempt both independently. */
    suspend fun forget(): Boolean = withContext(Dispatchers.IO) {
        synchronized(lock) {
            val removed = try { prefs.edit().remove(BLOB).commit() } catch (_: Exception) { false }
            val deleted = try {
                val store = keyStore()
                if (store.containsAlias(ALIAS)) store.deleteEntry(ALIAS)
                !store.containsAlias(ALIAS)
            } catch (_: Exception) { false }
            removed && deleted
        }
    }
}
