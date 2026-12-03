package com.example.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Core local cryptography engine for PHANTOM:
 * - Android Keystore AES-256-GCM master key for Vault files, Secure Notes, Password Vault
 * - Salted slow PBKDF2-HMAC-SHA256 (120,000 iterations) for PIN hashing (zero plain-text storage, zero logging)
 * - Password-derived AES-256-GCM for portable encrypted .phb local backups
 * - SHA-256 integrity checksums
 */
object KeystoreCryptoEngine {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS = "phantom_master_vault_key_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    private const val PIN_PBKDF2_ITERATIONS = 120_000
    private const val BACKUP_PBKDF2_ITERATIONS = 150_000
    private const val KEY_LENGTH_BITS = 256

    private val secureRandom = SecureRandom()

    fun isHardwareKeystoreReady(): Boolean {
        return runCatching {
            getOrCreateKeystoreKey()
            true
        }.getOrDefault(false)
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existingKey = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existingKey != null) return existingKey

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(KEY_LENGTH_BITS)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun regenerateKeystoreKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.deleteEntry(KEY_ALIAS)
        }
        getOrCreateKeystoreKey()
    }

    fun encryptText(plainText: String): String {
        val encrypted = encryptBytes(plainText.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    fun decryptText(cipherBase64: String): Result<String> {
        return runCatching {
            val raw = Base64.decode(cipherBase64, Base64.NO_WRAP)
            val plainBytes = decryptBytes(raw).getOrThrow()
            String(plainBytes, Charsets.UTF_8)
        }
    }

    fun encryptBytes(plainBytes: ByteArray): ByteArray {
        val key = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        try {
            cipher.init(Cipher.ENCRYPT_MODE, key)
        } catch (_: KeyPermanentlyInvalidatedException) {
            regenerateKeystoreKey()
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKeystoreKey())
        }
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainBytes)
        return ByteArray(1 + iv.size + cipherBytes.size).apply {
            this[0] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(cipherBytes, 0, this, 1 + iv.size, cipherBytes.size)
        }
    }

    fun decryptBytes(payload: ByteArray): Result<ByteArray> = runCatching {
        require(payload.size > 1 + GCM_IV_LENGTH) { "Corrupted encrypted payload" }
        val ivLen = payload[0].toInt() and 0xFF
        val iv = payload.copyOfRange(1, 1 + ivLen)
        val cipherBytes = payload.copyOfRange(1 + ivLen, payload.size)
        val key = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(cipherBytes)
    }

    /**
     * Generates a random salt and computes a slow PBKDF2-HMAC-SHA256 hash of the PIN.
     * Returns Pair(hashBase64, saltBase64). Never logs the PIN.
     */
    fun hashPin(pinChars: CharArray): Pair<String, String> {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val hash = pbkdf2(pinChars, salt, PIN_PBKDF2_ITERATIONS)
        pinChars.fill('\u0000')
        return Base64.encodeToString(hash, Base64.NO_WRAP) to
            Base64.encodeToString(salt, Base64.NO_WRAP)
    }

    fun verifyPin(pinChars: CharArray, expectedHashB64: String, saltB64: String): Boolean {
        if (expectedHashB64.isBlank() || saltB64.isBlank()) return false
        val salt = Base64.decode(saltB64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(expectedHashB64, Base64.NO_WRAP)
        val actualHash = pbkdf2(pinChars, salt, PIN_PBKDF2_ITERATIONS)
        pinChars.fill('\u0000')
        return MessageDigest.isEqual(expectedHash, actualHash)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    /**
     * Password-based AES-256-GCM encryption for portable .phb backup archives.
     * Format: [4B magic "PHB1"][16B salt][12B iv][ciphertext+tag]
     */
    fun encryptWithPassword(plainBytes: ByteArray, password: String): ByteArray {
        val salt = ByteArray(16).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_LENGTH).also { secureRandom.nextBytes(it) }
        val keyBytes = pbkdf2(password.toCharArray(), salt, BACKUP_PBKDF2_ITERATIONS)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherText = cipher.doFinal(plainBytes)
        val magic = "PHB1".toByteArray(Charsets.US_ASCII)
        return ByteArray(magic.size + salt.size + iv.size + cipherText.size).apply {
            var offset = 0
            System.arraycopy(magic, 0, this, offset, magic.size); offset += magic.size
            System.arraycopy(salt, 0, this, offset, salt.size); offset += salt.size
            System.arraycopy(iv, 0, this, offset, iv.size); offset += iv.size
            System.arraycopy(cipherText, 0, this, offset, cipherText.size)
        }
    }

    fun decryptWithPassword(archiveBytes: ByteArray, password: String): Result<ByteArray> = runCatching {
        require(archiveBytes.size > 32) { "Invalid backup file size" }
        val magic = String(archiveBytes.copyOfRange(0, 4), Charsets.US_ASCII)
        require(magic == "PHB1") { "Unsupported or invalid PHANTOM backup format" }
        val salt = archiveBytes.copyOfRange(4, 20)
        val iv = archiveBytes.copyOfRange(20, 32)
        val cipherText = archiveBytes.copyOfRange(32, archiveBytes.size)
        val keyBytes = pbkdf2(password.toCharArray(), salt, BACKUP_PBKDF2_ITERATIONS)
        val keySpec = SecretKeySpec(keyBytes, "AES")
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, keySpec, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(cipherText)
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
