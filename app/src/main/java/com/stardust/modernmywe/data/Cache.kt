package com.stardust.modernmywe.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** The last line the portal sent, with the moment it arrived. */
data class CachedLine(val data: LineData, val atMillis: Long)

/**
 * Keeps the last parsed line in this app's private storage so the app can open offline. It holds
 * only what the portal already showed the owner; the sign-in itself stays in the keystore vault.
 */
object LineCache {
    private const val PREFS = "mmw_cache"
    private const val KEY = "line"

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun save(context: Context, data: LineData, atMillis: Long) {
        prefs(context).edit().putString(KEY, encode(data, atMillis)).apply()
    }

    fun load(context: Context): CachedLine? {
        val raw = prefs(context).getString(KEY, null) ?: return null
        return try { decode(raw) } catch (e: Exception) { null }
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY).apply()
    }

    /** Pure JSON codec for the cached line, so it can be tested without a device. */
    internal fun encode(d: LineData, atMillis: Long): String {
        val root = JSONObject()
        root.put("at", atMillis)
        d.number?.let { root.put("number", it) }
        d.subscriberName?.let { root.put("subscriber", it) }
        d.balanceEgp?.let { root.put("balance", it) }
        root.put("lineCount", d.lineCount)
        d.plan?.let { p ->
            val o = JSONObject()
            o.put("name", p.name)
            p.nameAr?.let { o.put("nameAr", it) }
            p.renewalMillis?.let { o.put("renewal", it) }
            p.daysToRenewal?.let { o.put("days", it) }
            root.put("plan", o)
        }
        val lines = JSONArray()
        d.lines.forEach { l -> lines.put(JSONObject().put("n", l.number)) }
        root.put("lines", lines)
        val units = JSONArray()
        d.units.forEach { u ->
            val o = JSONObject()
            o.put("name", u.name)
            u.offeringName?.let { o.put("offering", it) }
            u.measureUnit?.let { o.put("unit", it) }
            o.put("total", u.total)
            o.put("used", u.used)
            o.put("remain", u.remain)
            u.expireMillis?.let { o.put("expire", it) }
            units.put(o)
        }
        root.put("units", units)
        val recharges = JSONArray()
        d.recharges.forEach { r ->
            val o = JSONObject()
            o.put("amount", r.amountEgp)
            o.put("at", r.atMillis)
            r.balanceAfterEgp?.let { o.put("after", it) }
            recharges.put(o)
        }
        root.put("recharges", recharges)
        val addOns = JSONArray()
        d.addOns.forEach { a ->
            val o = JSONObject()
            o.put("name", a.name)
            a.nameAr?.let { o.put("nameAr", it) }
            a.expiryMillis?.let { o.put("expire", it) }
            a.priceEgp?.let { o.put("price", it) }
            addOns.put(o)
        }
        root.put("addOns", addOns)
        return root.toString()
    }

    internal fun decode(raw: String): CachedLine? {
        val root = JSONObject(raw)
        val at = root.optLong("at", 0L)
        if (at <= 0L) return null
        val planObj = root.optJSONObject("plan")
        val plan = planObj?.let {
            Plan(
                it.optString("name", "Plan"),
                if (it.has("renewal")) it.optLong("renewal") else null,
                if (it.has("days")) it.optInt("days") else null,
                it.optString("nameAr").takeIf { v -> v.isNotBlank() },
            )
        }
        val linesArr = root.optJSONArray("lines")
        val lines = ArrayList<LineRef>()
        if (linesArr != null) for (i in 0 until linesArr.length()) {
            val n = linesArr.optJSONObject(i)?.optString("n").orEmpty()
            if (n.isNotBlank()) lines += LineRef(n)
        }
        val unitsArr = root.optJSONArray("units")
        val units = ArrayList<UnitTab>()
        if (unitsArr != null) for (i in 0 until unitsArr.length()) {
            val o = unitsArr.optJSONObject(i) ?: continue
            units += UnitTab(
                o.optString("name", "Usage"),
                o.optString("offering").takeIf { it.isNotBlank() },
                o.optDouble("total", 0.0),
                o.optDouble("used", 0.0),
                o.optDouble("remain", 0.0),
                if (o.has("expire")) o.optLong("expire") else null,
                o.optString("unit").takeIf { v -> v.isNotBlank() },
            )
        }
        val recArr = root.optJSONArray("recharges")
        val recharges = ArrayList<Recharge>()
        if (recArr != null) for (i in 0 until recArr.length()) {
            val o = recArr.optJSONObject(i) ?: continue
            recharges += Recharge(
                o.optDouble("amount", 0.0),
                o.optLong("at", 0L),
                if (o.has("after")) o.optDouble("after") else null,
            )
        }
        val addArr = root.optJSONArray("addOns")
        val addOns = ArrayList<AddOn>()
        if (addArr != null) for (i in 0 until addArr.length()) {
            val o = addArr.optJSONObject(i) ?: continue
            addOns += AddOn(
                o.optString("name", "Add-on"),
                if (o.has("expire")) o.optLong("expire") else null,
                if (o.has("price")) o.optDouble("price") else null,
                o.optString("nameAr").takeIf { v -> v.isNotBlank() },
            )
        }
        return CachedLine(
            LineData(
                number = root.optString("number").takeIf { it.isNotBlank() },
                plan = plan,
                balanceEgp = if (root.has("balance")) root.optDouble("balance") else null,
                units = units,
                recharges = recharges,
                addOns = addOns,
                lineCount = root.optInt("lineCount", lines.size.coerceAtLeast(1)),
                lines = lines,
                subscriberName = root.optString("subscriber").takeIf { v -> v.isNotBlank() },
            ),
            at,
        )
    }
}
