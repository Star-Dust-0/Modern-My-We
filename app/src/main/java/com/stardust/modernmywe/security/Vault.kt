package com.stardust.modernmywe.security

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/**
 * The saved line sign-in is one AES-GCM blob in this app's private preferences.
 *
 * The key lives in the Android keystore, needs a strong biometric for every use, and is thrown away
 * when the enrolled fingerprints change. So the blob can only be read right after the phone
 * recognised the owner's fingerprint. No value written here is ever logged or exported.
 */
object Vault {
    private const val ALIAS = "mmw_creds_v1"
    private const val PREFS = "mmw_secure"
    private const val BLOB = "creds"
    private const val IV_LEN = 12

    private fun ks(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasSaved(context: Context): Boolean = prefs(context).contains(BLOB) && ks().containsAlias(ALIAS)

    /** Drops the blob and the key. Used by "clear saved data" and after the key was invalidated. */
    fun wipe(context: Context) {
        prefs(context).edit().clear().apply()
        try { ks().deleteEntry(ALIAS) } catch (e: Exception) { }
    }

    private fun key(): java.security.Key {
        val store = ks()
        val existing = store.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) return existing.secretKey
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(true)
            .setInvalidatedByBiometricEnrollment(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            spec.setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
        } else {
            @Suppress("DEPRECATION")
            spec.setUserAuthenticationValidityDurationSeconds(-1)
        }
        gen.init(spec.build())
        return gen.generateKey()
    }

    /** Cipher for a fresh save. Hand it to the biometric prompt as its CryptoObject. */
    fun encryptCipher(): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key()) }

    /** Cipher for reading the saved blob, already keyed with the stored IV. */
    fun decryptCipher(context: Context): Cipher {
        val blob = blob(context)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob.copyOfRange(0, IV_LEN)))
        return cipher
    }

    fun store(context: Context, cipher: Cipher, plain: String) {
        val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val blob = cipher.iv + ct
        prefs(context).edit().putString(BLOB, Base64.encodeToString(blob, Base64.NO_WRAP)).apply()
    }

    fun read(context: Context, cipher: Cipher): String {
        val blob = blob(context)
        return String(cipher.doFinal(blob, IV_LEN, blob.size - IV_LEN), Charsets.UTF_8)
    }

    private fun blob(context: Context): ByteArray {
        val s = prefs(context).getString(BLOB, null) ?: throw IllegalStateException("nothing saved")
        return Base64.decode(s, Base64.NO_WRAP)
    }
}
