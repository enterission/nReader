package no.mangareader.app

import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Versioned, authenticated encryption envelope. The production key never leaves Android Keystore. */
internal object CredentialCipher {
    private const val MAX_BYTES = 8192
    private val aad = "MangaReader/API credential/v1".toByteArray(Charsets.UTF_8)
    fun encrypt(key: SecretKey, clear: ByteArray): String {
        require(clear.size in 1..MAX_BYTES)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        // Let the provider generate a new random IV for each save.
        cipher.init(Cipher.ENCRYPT_MODE, key)
        require(cipher.iv.size == 12)
        cipher.updateAAD(aad)
        val encrypted = cipher.doFinal(clear)
        val encoder = Base64.getEncoder()
        return "v1:${encoder.encodeToString(cipher.iv)}:${encoder.encodeToString(encrypted)}"
    }
    fun decrypt(key: SecretKey, envelope: String): ByteArray {
        require(envelope.length in 1..12000)
        val parts = envelope.split(':', limit = 3)
        require(parts.size == 3 && parts[0] == "v1")
        val decoder = Base64.getDecoder()
        val iv = decoder.decode(parts[1])
        val encrypted = decoder.decode(parts[2])
        require(iv.size == 12 && encrypted.size in 17..(MAX_BYTES + 16))
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(encrypted)
    }
}
