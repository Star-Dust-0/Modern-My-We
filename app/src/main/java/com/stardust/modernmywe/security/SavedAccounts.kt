package com.stardust.modernmywe.security

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

/**
 * One saved line, described without its password.
 *
 * The list of these is what the sign-in screen draws before the phone has been unlocked: a number,
 * what kind of service it is, an optional nickname and when it was last used. No password, no blob,
 * nothing that would be worth reading from a backup - which is why it can live in plain preferences
 * while the sign-in itself stays behind the keystore.
 */
@Immutable
data class SavedAccountMeta(
    val id: String,
    val number: String,
    val serviceType: String? = null,
    val label: String? = null,
    val lastUsedMillis: Long = 0L,
) {
    companion object {
        /**
         * One key per line. The service type is part of it because the same number can be a mobile
         * and a landline on the same portal, and those are two different sign-ins.
         */
        fun idFor(number: String, serviceType: String?): String = number + "|" + serviceType.orEmpty()
    }
}

/**
 * The saved accounts' index: a JSON array in the vault's own preferences. Pure Kotlin, so the whole
 * of it - the codec, the ordering, renaming and removing - is tested without a device.
 */
object SavedAccounts {

    private const val K_ID = "id"
    private const val K_NUMBER = "number"
    private const val K_SERVICE = "serviceType"
    private const val K_LABEL = "label"
    private const val K_LAST = "lastUsed"

    /** The list as one JSON string. */
    fun encode(list: List<SavedAccountMeta>): String {
        val arr = JSONArray()
        for (a in list) {
            arr.put(
                JSONObject()
                    .put(K_ID, a.id)
                    .put(K_NUMBER, a.number)
                    .put(K_SERVICE, a.serviceType ?: JSONObject.NULL)
                    .put(K_LABEL, a.label ?: JSONObject.NULL)
                    .put(K_LAST, a.lastUsedMillis),
            )
        }
        return arr.toString()
    }

    /** The list back, skipping anything unreadable instead of losing the whole index over it. */
    fun decode(raw: String?): List<SavedAccountMeta> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = try { JSONArray(raw) } catch (e: Exception) { return emptyList() }
        val out = ArrayList<SavedAccountMeta>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString(K_ID).takeIf { it.isNotBlank() } ?: continue
            val number = o.optString(K_NUMBER).takeIf { it.isNotBlank() } ?: continue
            out += SavedAccountMeta(
                id = id,
                number = number,
                serviceType = o.optString(K_SERVICE).takeIf { it.isNotBlank() },
                label = o.optString(K_LABEL).takeIf { it.isNotBlank() },
                lastUsedMillis = o.optLong(K_LAST, 0L),
            )
        }
        return out
    }

    /** Newest used first: the line the owner opened last is the one they are most likely to want. */
    fun sorted(list: List<SavedAccountMeta>): List<SavedAccountMeta> =
        list.sortedByDescending { it.lastUsedMillis }

    /** Adds [meta], or replaces the entry with the same id while keeping the nickname it had. */
    fun upsert(list: List<SavedAccountMeta>, meta: SavedAccountMeta): List<SavedAccountMeta> {
        val existing = list.firstOrNull { it.id == meta.id }
        val merged = if (existing != null) meta.copy(label = meta.label ?: existing.label) else meta
        return sorted(list.filterNot { it.id == meta.id } + merged)
    }

    fun rename(list: List<SavedAccountMeta>, id: String, label: String?): List<SavedAccountMeta> =
        sorted(list.map { if (it.id == id) it.copy(label = label?.takeIf { l -> l.isNotBlank() }) else it })

    fun remove(list: List<SavedAccountMeta>, id: String): List<SavedAccountMeta> =
        sorted(list.filterNot { it.id == id })

    fun touch(list: List<SavedAccountMeta>, id: String, atMillis: Long): List<SavedAccountMeta> =
        sorted(list.map { if (it.id == id) it.copy(lastUsedMillis = atMillis) else it })
}
