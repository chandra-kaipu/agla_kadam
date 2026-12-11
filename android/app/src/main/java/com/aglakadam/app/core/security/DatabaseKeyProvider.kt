package com.aglakadam.app.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Wraps a random 256-bit SQLCipher passphrase using an Android Keystore AES/GCM key.
 * Keys never leave the device; deleting data removes both the wrapped blob and keystore alias.
 */
class DatabaseKeyProvider(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    @Synchronized
    fun getOrCreateDatabasePassphrase(): ByteArray {
        val existingCipher = prefs.getString(KEY_WRAPPED_PASSPHRASE, null)
        val existingIv = prefs.getString(KEY_PASSPHRASE_IV, null)
        if (existingCipher != null && existingIv != null) {
            return unwrapPassphrase(
                wrapped = Base64.decode(existingCipher, Base64.NO_WRAP),
                iv = Base64.decode(existingIv, Base64.NO_WRAP)
            )
        }

        val rawPassphrase = ByteArray(32)
        SecureRandom().nextBytes(rawPassphrase)
        val (wrapped, iv) = wrapPassphrase(rawPassphrase)
        prefs.edit()
            .putString(KEY_WRAPPED_PASSPHRASE, Base64.encodeToString(wrapped, Base64.NO_WRAP))
            .putString(KEY_PASSPHRASE_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
            .commit()
        return rawPassphrase
    }

    @Synchronized
    fun clearKeys() {
        prefs.edit().clear().commit()
        runCatching {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (ks.containsAlias(KEYSTORE_ALIAS)) {
                ks.deleteEntry(KEYSTORE_ALIAS)
            }
        }
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun wrapPassphrase(rawPassphrase: ByteArray): Pair<ByteArray, ByteArray> {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        return cipher.doFinal(rawPassphrase) to cipher.iv
    }

    private fun unwrapPassphrase(wrapped: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(wrapped)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "aglakadam_sqlcipher_master_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "aglakadam_keystore_meta"
        private const val KEY_WRAPPED_PASSPHRASE = "wrapped_db_passphrase"
        private const val KEY_PASSPHRASE_IV = "wrapped_db_iv"
    }
}
