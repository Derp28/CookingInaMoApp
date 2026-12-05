package com.example.cookinginamoapp.utils

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object TotpSecretManager {

    private const val ANDROID_KEYSTORE = "AndroidKeyStore"

    private const val KEY_ALIAS =
        "cooking_inamo_totp_key_v1"

    private const val TRANSFORMATION =
        "AES/GCM/NoPadding"

    private const val GCM_TAG_LENGTH = 128
    private const val IV_LENGTH = 12

    /**
     * Encrypts a plain TOTP secret.
     *
     * Returns a Base64 string containing:
     * IV + encrypted data + authentication tag.
     */
    fun encryptSecret(secret: String): String {
        require(secret.isNotBlank()) {
            "TOTP secret cannot be empty."
        }

        try {
            val key = getOrCreateSecretKey()

            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)

            val iv = cipher.iv
            val encryptedBytes = cipher.doFinal(
                secret.toByteArray(Charsets.UTF_8)
            )

            val combined = ByteBuffer.allocate(
                iv.size + encryptedBytes.size
            ).apply {
                put(iv)
                put(encryptedBytes)
            }.array()

            return Base64.encodeToString(
                combined,
                Base64.NO_WRAP
            )

        } catch (e: Exception) {
            throw IllegalStateException(
                "Unable to encrypt TOTP secret.",
                e
            )
        }
    }

    /**
     * Decrypts a previously encrypted TOTP secret.
     */
    fun decryptSecret(encryptedSecret: String): String {
        require(encryptedSecret.isNotBlank()) {
            "Encrypted TOTP secret cannot be empty."
        }

        try {
            val combined = Base64.decode(
                encryptedSecret,
                Base64.NO_WRAP
            )

            require(combined.size > IV_LENGTH) {
                "Invalid encrypted TOTP secret."
            }

            val buffer = ByteBuffer.wrap(combined)

            val iv = ByteArray(IV_LENGTH)
            buffer.get(iv)

            val encryptedBytes = ByteArray(
                buffer.remaining()
            )
            buffer.get(encryptedBytes)

            val key = getOrCreateSecretKey()

            val cipher = Cipher.getInstance(TRANSFORMATION)

            val gcmSpec = GCMParameterSpec(
                GCM_TAG_LENGTH,
                iv
            )

            cipher.init(
                Cipher.DECRYPT_MODE,
                key,
                gcmSpec
            )

            val decryptedBytes = cipher.doFinal(
                encryptedBytes
            )

            return String(
                decryptedBytes,
                Charsets.UTF_8
            )

        } catch (e: Exception) {
            throw IllegalStateException(
                "Unable to decrypt TOTP secret. The key may be unavailable or the data may be invalid.",
                e
            )
        }
    }

    /**
     * Gets the existing Android Keystore key.
     * Creates one if it does not exist.
     */
    private fun getOrCreateSecretKey(): SecretKey {

        val keyStore = java.security.KeyStore.getInstance(
            ANDROID_KEYSTORE
        )

        keyStore.load(null)

        val existingKey = keyStore.getKey(
            KEY_ALIAS,
            null
        ) as? SecretKey

        if (existingKey != null) {
            return existingKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )

        val keySpec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or
                    KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(
                KeyProperties.ENCRYPTION_PADDING_NONE
            )
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(keySpec)

        return keyGenerator.generateKey()
    }
}
