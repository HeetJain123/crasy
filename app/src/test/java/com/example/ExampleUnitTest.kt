package com.example

import com.example.crypto.CryptoEngine
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleUnitTest {
  @Test
  fun testCryptographicEngine() {
    // 1. Generate key pair
    val keyPair = CryptoEngine.generateKeyPair()

    // 2. Plaintext payload
    val plainText = "COVERT DISPATCH: MEET AT GENEVA SAFEHOUSE ALPHA AT 0400"

    // 3. Encrypt payload
    val encrypted = CryptoEngine.encrypt(plainText, keyPair.public)
    assertNotEquals(plainText, encrypted.cipherText)
    assertTrue(encrypted.cipherText.isNotEmpty())
    assertTrue(encrypted.iv.isNotEmpty())
    assertTrue(encrypted.encryptedAesKey.isNotEmpty())

    // 4. Decrypt payload
    val decrypted = CryptoEngine.decrypt(encrypted, keyPair.private)
    assertEquals(plainText, decrypted)

    // 5. Checksum integrity hashing
    val checksum1 = CryptoEngine.calculateChecksum(plainText)
    val checksum2 = CryptoEngine.calculateChecksum(plainText)
    assertEquals(checksum1, checksum2)
    assertEquals(64, checksum1.length) // SHA-256 is 64 hex characters
  }
}
