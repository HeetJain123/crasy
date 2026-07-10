package com.example.crypto

import android.util.Base64
import java.security.*
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoEngine {
    private const val RSA_ALGORITHM = "RSA"
    private const val AES_ALGORITHM = "AES"
    private const val AES_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val RSA_TRANSFORMATION = "RSA/ECB/PKCS1Padding"
    private const val GCM_TAG_LENGTH = 128
    private const val GCM_IV_LENGTH = 12

    // Helper to generate RSA key pair
    fun generateKeyPair(): KeyPair {
        val keyGen = KeyPairGenerator.getInstance(RSA_ALGORITHM)
        keyGen.initialize(2048)
        return keyGen.generateKeyPair()
    }

    // Encrypts payload with hybrid encryption
    fun encrypt(plainText: String, recipientPublicKey: PublicKey): EncryptedPayload {
        // 1. Generate random AES key
        val keyGen = KeyGenerator.getInstance(AES_ALGORITHM)
        keyGen.init(256)
        val aesKey = keyGen.generateKey()

        // 2. Encrypt text with AES key
        val aesCipher = Cipher.getInstance(AES_TRANSFORMATION)
        val iv = ByteArray(GCM_IV_LENGTH)
        SecureRandom().nextBytes(iv)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        aesCipher.init(Cipher.ENCRYPT_MODE, aesKey, gcmSpec)
        val cipherBytes = aesCipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        // 3. Encrypt AES key with recipient's RSA public key
        val rsaCipher = Cipher.getInstance(RSA_TRANSFORMATION)
        rsaCipher.init(Cipher.ENCRYPT_MODE, recipientPublicKey)
        val encryptedAesKey = rsaCipher.doFinal(aesKey.encoded)

        // Return Base64 encoded payload components
        return EncryptedPayload(
            encryptedAesKey = Base64.encodeToString(encryptedAesKey, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            cipherText = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        )
    }

    // Decrypts hybrid encrypted payload
    fun decrypt(payload: EncryptedPayload, recipientPrivateKey: PrivateKey): String {
        // 1. Decrypt AES key using recipient's RSA private key
        val rsaCipher = Cipher.getInstance(RSA_TRANSFORMATION)
        rsaCipher.init(Cipher.DECRYPT_MODE, recipientPrivateKey)
        val encryptedAesKeyBytes = Base64.decode(payload.encryptedAesKey, Base64.NO_WRAP)
        val aesKeyBytes = rsaCipher.doFinal(encryptedAesKeyBytes)
        val aesKey: SecretKey = SecretKeySpec(aesKeyBytes, AES_ALGORITHM)

        // 2. Decrypt ciphertext using AES key
        val aesCipher = Cipher.getInstance(AES_TRANSFORMATION)
        val iv = Base64.decode(payload.iv, Base64.NO_WRAP)
        val gcmSpec = GCMParameterSpec(GCM_TAG_LENGTH, iv)
        aesCipher.init(Cipher.DECRYPT_MODE, aesKey, gcmSpec)
        val cipherBytes = Base64.decode(payload.cipherText, Base64.NO_WRAP)
        val plainBytes = aesCipher.doFinal(cipherBytes)

        return String(plainBytes, Charsets.UTF_8)
    }

    // Helper to calculate SHA-256 checksum for file integrity
    fun calculateChecksum(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(text.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}

data class EncryptedPayload(
    val encryptedAesKey: String,
    val iv: String,
    val cipherText: String
)
