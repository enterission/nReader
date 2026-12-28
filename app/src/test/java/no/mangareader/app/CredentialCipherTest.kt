package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test
import java.util.Base64
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

class CredentialCipherTest {
    private fun key(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val example = "fictional-test-credential-only".toByteArray(Charsets.UTF_8)

    @Test fun encryptedEnvelopeRoundTrip() {
        val secret=key()
        val encoded=CredentialCipher.encrypt(secret, example)
        assertTrue(encoded.startsWith("v1:"))
        assertFalse(encoded.contains(example.toString(Charsets.UTF_8)))
        assertArrayEquals(example, CredentialCipher.decrypt(secret, encoded))
    }

    @Test fun newRandomIvForEverySavedCredential() {
        val secret=key()
        val first=CredentialCipher.encrypt(secret, example)
        val second=CredentialCipher.encrypt(secret, example)
        assertNotEquals(first, second)
        assertNotEquals(first.split(':')[1], second.split(':')[1])
        assertArrayEquals(example, CredentialCipher.decrypt(secret, second))
    }

    @Test fun tamperedCiphertextRejected() {
        val secret=key()
        val parts=CredentialCipher.encrypt(secret, example).split(':').toMutableList()
        val bytes=Base64.getDecoder().decode(parts[2])
        bytes[0]=(bytes[0].toInt() xor 1).toByte()
        parts[2]=Base64.getEncoder().encodeToString(bytes)
        assertThrows(Exception::class.java){ CredentialCipher.decrypt(secret,parts.joinToString(":")) }
    }

    @Test fun wrongKeyRejected() {
        val encoded=CredentialCipher.encrypt(key(),example)
        assertThrows(Exception::class.java){ CredentialCipher.decrypt(key(),encoded) }
    }

    @Test fun invalidEnvelopeRejected() {
        val secret=key()
        for(value in listOf("","plaintext","v2:AA:AA","v1:AA:AA","x".repeat(12001)))
            assertThrows(Exception::class.java){ CredentialCipher.decrypt(secret,value) }
    }
}
