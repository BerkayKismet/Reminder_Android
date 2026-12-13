package com.example.lifeos.data.sync

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.crypto.tink.Aead
import com.google.crypto.tink.KeyTemplates
import com.google.crypto.tink.RegistryConfiguration
import com.google.crypto.tink.aead.AeadConfig
import com.google.crypto.tink.integration.android.AndroidKeysetManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Sync parolalarını Keystore destekli Tink [Aead] ile şifreleyip SharedPreferences'ta tutar.
 * Eski EncryptedSharedPreferences / düz metin fallback değerlerini bir kez taşır.
 */
@Singleton
class SyncSecretsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    private val cipher: SyncSecretCipher? = runCatching {
        SyncSecretCipher(createAead(context))
    }.getOrNull()

    init {
        migrateLegacyIfNeeded()
    }

    fun hasPassphrase(): Boolean =
        !prefs.getString(KEY_PASSPHRASE, null).isNullOrEmpty()

    fun readPassphrase(): CharArray? =
        readSecret(KEY_PASSPHRASE)

    fun savePassphrase(passphrase: CharArray) {
        saveSecret(KEY_PASSPHRASE, passphrase)
    }

    fun clearPassphrase() {
        prefs.edit { remove(KEY_PASSPHRASE) }
    }

    fun hasWebDavPassword(): Boolean =
        !prefs.getString(KEY_WEBDAV_PASSWORD, null).isNullOrEmpty()

    fun readWebDavPassword(): CharArray? =
        readSecret(KEY_WEBDAV_PASSWORD)

    fun saveWebDavPassword(password: CharArray) {
        saveSecret(KEY_WEBDAV_PASSWORD, password)
    }

    fun clearWebDavPassword() {
        prefs.edit { remove(KEY_WEBDAV_PASSWORD) }
    }

    private fun readSecret(key: String): CharArray? {
        val stored = prefs.getString(key, null) ?: return null
        if (stored.isEmpty()) return null
        val activeCipher = cipher ?: return stored.toCharArray()
        return activeCipher.decrypt(stored, key)
    }

    private fun saveSecret(key: String, secret: CharArray) {
        val activeCipher = cipher
        val value = if (activeCipher != null) {
            activeCipher.encrypt(secret, key)
        } else {
            // Keystore / Tink yoksa en azından process içi fallback (eski davranış).
            String(secret)
        }
        prefs.edit { putString(key, value) }
    }

    private fun migrateLegacyIfNeeded() {
        if (hasPassphrase() || hasWebDavPassword()) return

        val legacyPassphrase = readLegacyPassphrase()
        val legacyWebDav = readLegacyWebDavPassword()
        if ((legacyPassphrase == null) && (legacyWebDav == null)) return

        legacyPassphrase?.let { savePassphrase(it) }
        legacyWebDav?.let { saveWebDavPassword(it) }
        clearLegacyStores()
    }

    private fun readLegacyPassphrase(): CharArray? {
        readFromEncryptedPrefs(LEGACY_KEY_PASSPHRASE)?.let { return it }
        return readFromPlainFallback(LEGACY_KEY_PASSPHRASE)
    }

    private fun readLegacyWebDavPassword(): CharArray? {
        readFromEncryptedPrefs(LEGACY_KEY_WEBDAV_PASSWORD)?.let { return it }
        return readFromPlainFallback(LEGACY_KEY_WEBDAV_PASSWORD)
    }

    @Suppress("DEPRECATION")
    private fun readFromEncryptedPrefs(key: String): CharArray? {
        val encrypted = runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                context,
                LEGACY_ENCRYPTED_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }.getOrNull() ?: return null
        val value = encrypted.getString(key, null) ?: return null
        if (value.isEmpty()) return null
        return value.toCharArray()
    }

    private fun readFromPlainFallback(key: String): CharArray? {
        val fallback = context.getSharedPreferences(LEGACY_FALLBACK_FILE, Context.MODE_PRIVATE)
        val value = fallback.getString(key, null) ?: return null
        if (value.isEmpty()) return null
        return value.toCharArray()
    }

    @Suppress("DEPRECATION")
    private fun clearLegacyStores() {
        runCatching {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val encrypted = EncryptedSharedPreferences.create(
                context,
                LEGACY_ENCRYPTED_FILE,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
            encrypted.edit {
                remove(LEGACY_KEY_PASSPHRASE)
                remove(LEGACY_KEY_WEBDAV_PASSWORD)
            }
        }.onFailure {
            // Eski ESP yoksa veya açılamıyorsa sessizce devam et.
        }
        context.getSharedPreferences(LEGACY_FALLBACK_FILE, Context.MODE_PRIVATE).edit {
            remove(LEGACY_KEY_PASSPHRASE)
            remove(LEGACY_KEY_WEBDAV_PASSWORD)
        }
    }

    companion object {
        private const val FILE_NAME = "sync_secrets_cipher"
        private const val KEYSET_PREF_FILE = "sync_secrets_keyset"
        private const val KEYSET_NAME = "sync_secrets_aead"
        private const val MASTER_KEY_URI = "android-keystore://reminder_sync_secrets_master"

        private const val KEY_PASSPHRASE = "auto_sync_passphrase"
        private const val KEY_WEBDAV_PASSWORD = "webdav_password"

        private const val LEGACY_ENCRYPTED_FILE = "sync_secrets"
        private const val LEGACY_FALLBACK_FILE = "sync_secrets_fallback"
        private const val LEGACY_KEY_PASSPHRASE = "auto_sync_passphrase"
        private const val LEGACY_KEY_WEBDAV_PASSWORD = "webdav_password"

        @Throws(Exception::class)
        private fun createAead(context: Context): Aead {
            AeadConfig.register()
            return AndroidKeysetManager.Builder()
                .withSharedPref(context, KEYSET_NAME, KEYSET_PREF_FILE)
                .withKeyTemplate(KeyTemplates.get("AES256_GCM"))
                .withMasterKeyUri(MASTER_KEY_URI)
                .build()
                .keysetHandle
                .getPrimitive(RegistryConfiguration.get(), Aead::class.java)
        }
    }
}
