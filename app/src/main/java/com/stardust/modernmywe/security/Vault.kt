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
 * The saved line sign-ins: one AES-GCM blob per account in this app's private preferences, and one
 * plain index of what is saved (number, service type, nickname) that holds no secret at all.
 *
 * The key lives in the Android keystore, needs a strong biometric for every use, and is thrown away
 * when the enrolled fingerprints change. So a blob can only be read right after the phone recognised
 * the owner's fingerprint. No value written here is ever logged or exported.
 *
 * One blob per account is what makes the flow one prompt long: saving a new line encrypts one blob,
 * opening a saved line decrypts one blob, and deleting or renaming a line re-encrypts nothing. The
 * index is what lets the sign-in screen draw the list before the phone has asked for a fingerprint.
 */
object Vault {
    private const val ALIAS = "mmw_creds_v1"
    private const val PREFS = "mmw_secure"
    private const val META = "accounts_meta"
    /** The one blob older builds wrote, before there could be more than one line. */
    private const val LEGACY = "creds"
    private const val BLOB_PREFIX = "blob_"
    private const val IV_LEN = 12

    private fun ks(): KeyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Every saved line, newest used first. Contains no passwords. */
    fun listAccounts(context: Context): List<SavedAccountMeta> =
        SavedAccounts.sorted(SavedAccounts.decode(prefs(context).getString(META, null)))

    /** True while a blob from before multiple accounts is still waiting to be adopted. */
    fun hasLegacy(context: Context): Boolean = prefs(context).contains(LEGACY)

    /** Whether anything can be unlocked on this phone right now. */
    fun hasSaved(context: Context): Boolean =
        (listAccounts(context).isNotEmpty() || hasLegacy(context)) && ks().containsAlias(ALIAS)

    /** Drops every blob, the index and the key. Used by "clear saved data" and after invalidation. */
    fun wipeAll(context: Context) {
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

    /** Cipher for reading one saved account, already keyed with that blob's own IV. */
    fun decryptCipher(context: Context, accountId: String): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            val blob = blob(context, accountId)
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob.copyOfRange(0, IV_LEN)))
        }

    /** Cipher for the single blob an older build wrote, for the launch that adopts it. */
    fun legacyDecryptCipher(context: Context): Cipher =
        Cipher.getInstance("AES/GCM/NoPadding").apply {
            val blob = legacyBlob(context)
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, blob.copyOfRange(0, IV_LEN)))
        }

    /** Encrypts one account's JSON under its own IV and records it in the index. */
    fun storeAccount(context: Context, cipher: Cipher, meta: SavedAccountMeta, plainJson: String) {
        val ct = cipher.doFinal(plainJson.toByteArray(Charsets.UTF_8))
        val blob = cipher.iv + ct
        val index = SavedAccounts.upsert(listAccounts(context), meta)
        prefs(context).edit()
            .putString(BLOB_PREFIX + meta.id, Base64.encodeToString(blob, Base64.NO_WRAP))
            .putString(META, SavedAccounts.encode(index))
            .apply()
    }

    fun readAccount(context: Context, cipher: Cipher, accountId: String): String {
        val blob = blob(context, accountId)
        return String(cipher.doFinal(blob, IV_LEN, blob.size - IV_LEN), Charsets.UTF_8)
    }

    /** Reads the single blob an older build wrote, with the cipher [legacyDecryptCipher] returned. */
    fun readLegacy(context: Context, cipher: Cipher): String {
        val blob = legacyBlob(context)
        return String(cipher.doFinal(blob, IV_LEN, blob.size - IV_LEN), Charsets.UTF_8)
    }

    /**
     * Turns the one blob an older build wrote into the first entry of the index.
     *
     * The bytes are moved, not re-encrypted: the blob was written with the same keystore key, so it
     * is still readable under the new name, and adopting it costs no second fingerprint prompt.
     */
    fun adoptLegacy(context: Context, meta: SavedAccountMeta) {
        val p = prefs(context)
        val raw = p.getString(LEGACY, null) ?: return
        val index = SavedAccounts.upsert(listAccounts(context), meta)
        p.edit()
            .remove(LEGACY)
            .putString(BLOB_PREFIX + meta.id, raw)
            .putString(META, SavedAccounts.encode(index))
            .apply()
    }

    fun renameAccount(context: Context, accountId: String, label: String?) {
        val index = SavedAccounts.rename(listAccounts(context), accountId, label)
        prefs(context).edit().putString(META, SavedAccounts.encode(index)).apply()
    }

    fun touchAccount(context: Context, accountId: String, atMillis: Long) {
        val index = SavedAccounts.touch(listAccounts(context), accountId, atMillis)
        prefs(context).edit().putString(META, SavedAccounts.encode(index)).apply()
    }

    /** Removes one account's blob and its entry. The key goes when it was the last one. */
    fun removeAccount(context: Context, accountId: String) {
        val index = SavedAccounts.remove(listAccounts(context), accountId)
        val e = prefs(context).edit().remove(BLOB_PREFIX + accountId)
        if (index.isEmpty() && !hasLegacy(context)) {
            e.clear()
            try { ks().deleteEntry(ALIAS) } catch (ex: Exception) { }
        } else {
            e.putString(META, SavedAccounts.encode(index))
        }
        e.apply()
    }

    private fun blob(context: Context, accountId: String): ByteArray {
        val s = prefs(context).getString(BLOB_PREFIX + accountId, null)
            ?: throw IllegalStateException("nothing saved for this account")
        return Base64.decode(s, Base64.NO_WRAP)
    }

    private fun legacyBlob(context: Context): ByteArray {
        val s = prefs(context).getString(LEGACY, null) ?: throw IllegalStateException("nothing saved")
        return Base64.decode(s, Base64.NO_WRAP)
    }
}
