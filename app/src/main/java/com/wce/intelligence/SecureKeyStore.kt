package com.wce.intelligence

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

object SecureKeyStore {
    private const val STORE = "wce_secure_pairing"
    private const val KEY_ALIAS = "WCE_ANDROID_PAIRING_KEY"
    private const val PREF_KEY = "encrypted_app_key"

    private fun getSecretKey(): java.security.Key {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            "AndroidKeyStore"
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    fun save(context: android.content.Context, secret: String) {
        require(secret.isNotBlank()) { "Access key cannot be empty" }

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getSecretKey())
        val encrypted = cipher.doFinal(secret.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + encrypted

        context.getSharedPreferences(STORE, android.content.Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_KEY, Base64.encodeToString(combined, Base64.NO_WRAP))
            .apply()
    }

    fun load(context: android.content.Context): String? {
        val stored = context.getSharedPreferences(
            STORE,
            android.content.Context.MODE_PRIVATE
        ).getString(PREF_KEY, null) ?: return null

        return try {
            val combined = Base64.decode(stored, Base64.NO_WRAP)
            require(combined.size > 12)
            val iv = combined.copyOfRange(0, 12)
            val encrypted = combined.copyOfRange(12, combined.size)

            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                getSecretKey(),
                GCMParameterSpec(128, iv)
            )
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    fun clear(context: android.content.Context) {
        context.getSharedPreferences(STORE, android.content.Context.MODE_PRIVATE)
            .edit()
            .remove(PREF_KEY)
            .apply()
    }

    fun isPaired(context: android.content.Context): Boolean =
        load(context) != null
}
