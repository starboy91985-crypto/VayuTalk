package com.starboyzind.vayutalk.crypto

import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * End-to-End Encryption (E2EE) helper using AES-256-GCM.
 * Keys are deterministically derived from the shared Line Name + Passcode
 * so only devices with the exact same credentials can decrypt audio, chat, and files.
 */
object AesGcmCrypto {

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KEY_ALGORITHM = "AES"
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val KEY_LENGTH_BITS = 256
    private const val ITERATIONS = 12_000
    private const val IV_LENGTH_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    private val secureRandom = SecureRandom()

    fun deriveKey(lineName: String, passcode: String): SecretKey {
        val normalizedLine = lineName.trim().lowercase()
        val salt = MessageDigest.getInstance("SHA-256")
            .digest("VayuTalk::STARBOYZIND::$normalizedLine".toByteArray(Charsets.UTF_8))
        val spec = PBEKeySpec(passcode.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
        val keyBytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(keyBytes, KEY_ALGORITHM)
    }

    /**
     * Generates a public pairing fingerprint (non-secret) to verify both devices
     * are on the same Line Name without exposing the passcode.
     */
    fun lineFingerprint(lineName: String, passcode: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$lineName::$passcode::HANDSHAKE".toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    fun encrypt(plainBytes: ByteArray, key: SecretKey): ByteArray {
        val iv = ByteArray(IV_LENGTH_BYTES)
        secureRandom.nextBytes(iv)

        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val cipherText = cipher.doFinal(plainBytes)

        return ByteBuffer.allocate(IV_LENGTH_BYTES + cipherText.size)
            .put(iv)
            .put(cipherText)
            .array()
    }

    fun decrypt(encryptedBytes: ByteArray, key: SecretKey): ByteArray {
        require(encryptedBytes.size > IV_LENGTH_BYTES) { "Invalid encrypted payload" }
        val buffer = ByteBuffer.wrap(encryptedBytes)
        val iv = ByteArray(IV_LENGTH_BYTES)
        buffer.get(iv)
        val cipherText = ByteArray(buffer.remaining())
        buffer.get(cipherText)

        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        return cipher.doFinal(cipherText)
    }
}
