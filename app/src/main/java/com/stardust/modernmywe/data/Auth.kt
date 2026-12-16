package com.stardust.modernmywe.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** What went wrong, in words the user can act on. */
sealed class AuthFailure(val userMessage: String) {
    object WrongCredentials : AuthFailure("The service number or password is wrong.")
    object Network : AuthFailure("Can't reach my.te.eg. Check your connection and try again.")
    class Server(val httpCode: Int?) :
        AuthFailure("my.te.eg is having a problem${httpCode?.let { " (error $it)" } ?: ""}. Try again in a minute.")
    object NotConnected : AuthFailure("Sign-in isn't connected to my.te.eg in this build yet.")
    class Unknown(detail: String?) : AuthFailure(detail?.takeIf { it.isNotBlank() } ?: "Sign-in failed for an unknown reason.")
}

class AuthException(val failure: AuthFailure) : Exception(failure.userMessage)

/** Opaque session material. What goes in it is decided by the verified portal contract. */
data class Session(val payload: String)

/** Talks to my.te.eg. The real implementation follows the verified contract; nothing is guessed here. */
interface PortalApi {
    @Throws(AuthException::class)
    suspend fun signIn(number: String, password: String): Session
}

/** Placeholder until the portal contract is delivered. */
object UnconnectedPortalApi : PortalApi {
    override suspend fun signIn(number: String, password: String): Session =
        throw AuthException(AuthFailure.NotConnected)
}

interface SessionStore {
    fun save(session: Session)
    fun load(): Session?
    fun clear()
}

/** Keeps the session encrypted with an Android Keystore key. The password is never stored. */
class KeystoreSessionStore(context: Context) : SessionStore {
    private val prefs = context.applicationContext.getSharedPreferences("session", Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        gen.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build()
        )
        return gen.generateKey()
    }

    override fun save(session: Session) {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, key())
        val ct = c.doFinal(session.payload.toByteArray(Charsets.UTF_8))
        prefs.edit().putString("blob", Base64.encodeToString(c.iv, Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP)).apply()
    }

    override fun load(): Session? {
        val blob = prefs.getString("blob", null) ?: return null
        return try {
            val (iv, ct) = blob.split(":")
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, Base64.decode(iv, Base64.NO_WRAP)))
            Session(String(c.doFinal(Base64.decode(ct, Base64.NO_WRAP)), Charsets.UTF_8))
        } catch (e: Exception) {
            clear(); null
        }
    }

    override fun clear() { prefs.edit().remove("blob").apply() }

    private companion object { const val ALIAS = "modern_my_we_session" }
}
