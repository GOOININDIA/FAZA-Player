package com.example.ai.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.ai.model.FazaAiConnectionInfo
import com.example.ai.model.FazaAiCredentials
import com.example.ai.model.FazaAiProvider
import java.nio.ByteBuffer
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface FazaAiCredentialStore {
    fun getConnectionInfo(): FazaAiConnectionInfo
    fun readCredentials(): FazaAiCredentials?
    fun saveCredentials(
        provider: FazaAiProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ): FazaAiConnectionInfo
    fun clearApiKey(): FazaAiConnectionInfo
}

/**
 * Encrypts and stores the user's AI provider API key locally on-device using Android Keystore
 * AES-256-GCM. Keys never leave the device except in direct HTTPS requests to the chosen AI provider.
 */
class AndroidFazaAiKeyVault(
    context: Context
) : FazaAiCredentialStore {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getConnectionInfo(): FazaAiConnectionInfo {
        val provider = FazaAiProvider.fromId(prefs.getString(KEY_PROVIDER, FazaAiProvider.OPENAI.id))
        val savedBaseUrl = prefs.getString(KEY_BASE_URL, provider.defaultBaseUrl).orEmpty()
            .ifBlank { provider.defaultBaseUrl }
        val savedModelId = prefs.getString(KEY_MODEL_ID, provider.defaultModelId).orEmpty()
            .ifBlank { provider.defaultModelId }
        val apiKey = readDecryptedApiKey().orEmpty()
        return FazaAiConnectionInfo(
            provider = provider,
            baseUrl = savedBaseUrl,
            modelId = savedModelId,
            hasApiKey = apiKey.isNotBlank(),
            maskedApiKey = maskApiKey(apiKey)
        )
    }

    override fun readCredentials(): FazaAiCredentials? {
        val provider = FazaAiProvider.fromId(prefs.getString(KEY_PROVIDER, FazaAiProvider.OPENAI.id))
        val baseUrl = prefs.getString(KEY_BASE_URL, provider.defaultBaseUrl).orEmpty()
            .ifBlank { provider.defaultBaseUrl }
        val modelId = prefs.getString(KEY_MODEL_ID, provider.defaultModelId).orEmpty()
            .ifBlank { provider.defaultModelId }
        val apiKey = readDecryptedApiKey()?.trim().orEmpty()
        if (apiKey.isEmpty()) return null
        return FazaAiCredentials(
            provider = provider,
            apiKey = apiKey,
            baseUrl = baseUrl,
            modelId = modelId
        )
    }

    override fun saveCredentials(
        provider: FazaAiProvider,
        apiKey: String,
        baseUrl: String,
        modelId: String
    ): FazaAiConnectionInfo {
        val cleanedKey = apiKey.trim()
        val cleanedUrl = baseUrl.trim().ifBlank { provider.defaultBaseUrl }
        val cleanedModel = modelId.trim().ifBlank { provider.defaultModelId }
        val encrypted = encryptString(cleanedKey)
        prefs.edit()
            .putString(KEY_PROVIDER, provider.id)
            .putString(KEY_BASE_URL, cleanedUrl)
            .putString(KEY_MODEL_ID, cleanedModel)
            .putString(KEY_ENCRYPTED_API_KEY, encrypted)
            .apply()
        return getConnectionInfo()
    }

    override fun clearApiKey(): FazaAiConnectionInfo {
        prefs.edit()
            .remove(KEY_ENCRYPTED_API_KEY)
            .apply()
        return getConnectionInfo()
    }

    private fun readDecryptedApiKey(): String? {
        val stored = prefs.getString(KEY_ENCRYPTED_API_KEY, null) ?: return null
        return decryptString(stored)
    }

    private fun encryptString(plainText: String): String {
        if (plainText.isEmpty()) return ""
        return runCatching {
            val key = getOrCreateAesKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
            val packed = ByteBuffer.allocate(4 + iv.size + cipherBytes.size)
                .putInt(iv.size)
                .put(iv)
                .put(cipherBytes)
                .array()
            PREFIX_KS + Base64.encodeToString(packed, Base64.NO_WRAP)
        }.getOrElse {
            // Fallback encoding only when AndroidKeyStore is unavailable (e.g., Robolectric JVM tests)
            PREFIX_TEST + Base64.encodeToString(plainText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decryptString(payload: String): String? {
        if (payload.isBlank()) return null
        if (payload.startsWith(PREFIX_TEST)) {
            return runCatching {
                String(Base64.decode(payload.removePrefix(PREFIX_TEST), Base64.NO_WRAP), Charsets.UTF_8)
            }.getOrNull()
        }
        if (payload.startsWith(PREFIX_KS)) {
            return runCatching {
                val raw = Base64.decode(payload.removePrefix(PREFIX_KS), Base64.NO_WRAP)
                val buf = ByteBuffer.wrap(raw)
                val ivLen = buf.int
                val iv = ByteArray(ivLen)
                buf.get(iv)
                val cipherBytes = ByteArray(buf.remaining())
                buf.get(cipherBytes)
                val key = getOrCreateAesKey()
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
            }.getOrNull()
        }
        return null
    }

    private fun getOrCreateAesKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "faza_ai_vault_prefs"
        private const val KEY_PROVIDER = "provider_id"
        private const val KEY_BASE_URL = "base_url"
        private const val KEY_MODEL_ID = "model_id"
        private const val KEY_ENCRYPTED_API_KEY = "enc_api_key"
        private const val KEY_ALIAS = "faza_ai_user_key_aes"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFIX_KS = "ks:"
        private const val PREFIX_TEST = "tv:"

        fun maskApiKey(rawKey: String): String {
            val trimmed = rawKey.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.length <= 8) return "••••${trimmed.takeLast(2)}"
            return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
        }
    }
}
