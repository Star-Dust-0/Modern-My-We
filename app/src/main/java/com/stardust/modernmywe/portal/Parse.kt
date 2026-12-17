package com.stardust.modernmywe.portal

import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.LineData
import com.stardust.modernmywe.data.LineRef
import com.stardust.modernmywe.data.Plan
import com.stardust.modernmywe.data.Recharge
import com.stardust.modernmywe.data.UnitTab
import org.json.JSONArray
import org.json.JSONObject

/**
 * Builds [LineData] from the responses the portal page received. Only fields confirmed by the portal
 * recon are read; anything absent stays null or empty. Money is stored with four decimals, so it is divided by 10000.
 */
object PortalParser {
    private const val MONEY = 10000.0

    /** The path of a captured URL. Parsed without Android so the parser stays testable on the JVM. */
    private fun pathOf(url: String): String = try { java.net.URI(url).path.orEmpty() } catch (e: Exception) { "" }

    private fun latest(items: List<Captured>, suffix: String): Captured? =
        items.lastOrNull { it.status == 200 && pathOf(it.url).endsWith(suffix) }

    private fun obj(text: String): JSONObject? = try { JSONObject(text) } catch (e: Exception) { null }

    private fun JSONObject.num(key: String): Double? {
        if (!has(key) || isNull(key)) return null
        return when (val v = get(key)) {
            is Number -> v.toDouble()
            is String -> v.toDoubleOrNull()
            else -> null
        }
    }

    private fun JSONObject.long(key: String): Long? = num(key)?.toLong()
    private fun JSONObject.str(key: String): String? = if (has(key) && !isNull(key)) optString(key).takeIf { it.isNotBlank() } else null

    private fun JSONObject.arrayOrNull(key: String): JSONArray? = optJSONArray(key)

    /** Returns null until the balance and the consumption tabs have both arrived. */
    fun parse(items: List<Captured>): LineData? {
        val balance = latest(items, "queryBalance")?.let { obj(it.body) }
        val units = latest(items, "queryFreeUnit")?.let { obj(it.body) }
        if (balance == null || units == null) return null
        if (balance.optJSONObject("header")?.optString("retCode") != "0" || units.optJSONObject("header")?.optString("retCode") != "0") return null

        val balanceEgp = balance.optJSONObject("body")?.arrayOrNull("balanceInfo")?.optJSONObject(0)?.num("totalAmount")?.div(MONEY)

        val tabs = ArrayList<UnitTab>()
        val unitArray = units.optJSONArray("body")
        if (unitArray != null) for (i in 0 until unitArray.length()) {
            val t = unitArray.optJSONObject(i) ?: continue
            val total = t.num("total") ?: continue
            val used = t.num("used") ?: continue
            val remain = t.num("remain") ?: (total - used)
            tabs += UnitTab(t.str("tabName") ?: "Usage", t.str("offerName"), total, used, remain, t.long("expireTime"))
        }

        val recharges = ArrayList<Recharge>()
        val seen = HashSet<String>()
        for (c in items) {
            if (c.status != 200 || !pathOf(c.url).endsWith("queryRechargeLogCz")) continue
            val root = obj(c.body) ?: continue
            if (root.optJSONObject("header")?.optString("retCode") != "0") continue
            val rl = root.optJSONObject("body")?.arrayOrNull("rechargeList") ?: continue
            for (i in 0 until rl.length()) {
                val r = rl.optJSONObject(i) ?: continue
                val amount = r.num("rechargeAmount") ?: continue
                val at = r.long("tradeTime") ?: continue
                val key = r.str("transId") ?: "$at/$amount"
                if (!seen.add(key)) continue
                recharges += Recharge(amount / MONEY, at, r.num("newBalanceAmount")?.div(MONEY))
            }
        }
        recharges.sortByDescending { it.atMillis }

        var plan: Plan? = null
        val addOns = ArrayList<AddOn>()
        val off = latest(items, "getSubscribedOfferings")
        if (off != null) {
            val root = obj(off.body)
            val list = root?.optJSONObject("body")?.arrayOrNull("offeringList") ?: root?.arrayOrNull("offeringList")
            if (list != null) for (i in 0 until list.length()) {
                val o = list.optJSONObject(i) ?: continue
                if (o.optBoolean("main", false) && plan == null) {
                    plan = Plan(o.str("offerEnName") ?: "Plan", o.long("renewalDate"), o.num("remainingDaysForRenewal")?.toInt())
                } else if (o.optBoolean("addOn", false)) {
                    val price = o.num("price")?.div(MONEY)?.takeIf { it > 0.0 }
                    addOns += AddOn(o.str("offerEnName") ?: "Add-on", o.long("expiryDate"), price)
                }
            }
        }
        // Every line the portal lists, not only the first one, so the account screen can show them all.
        val lineArray = latest(items, "getAssociatedLines")?.let { obj(it.body) }?.optJSONObject("body")?.arrayOrNull("AssociatedNumbers")
        val lines = ArrayList<LineRef>()
        if (lineArray != null) for (i in 0 until lineArray.length()) {
            val serv = lineArray.optJSONObject(i)?.str("servNumber") ?: continue
            lines += LineRef(if (serv.length == 10 && serv.startsWith("1")) "0$serv" else serv)
        }
        return LineData(
            number = lines.firstOrNull()?.number,
            plan = plan,
            balanceEgp = balanceEgp,
            units = tabs,
            recharges = recharges,
            addOns = addOns,
            lineCount = lines.size.coerceAtLeast(1),
            lines = lines,
        )
    }
}
