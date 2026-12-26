package com.stardust.modernmywe.portal

import com.stardust.modernmywe.data.AddOn
import com.stardust.modernmywe.data.BillInfo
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

    /** The portal's bill answers, newest evidence first. */
    private val BILL_ENDPOINTS = listOf("queryUnpaidBill", "queryBill", "queryInvoice")

    /** The keys a portal response or request uses for the number it is about, in order of trust. */
    /**
     * The keys a portal response uses for the service number. An account id is not one of them: the
     * balance answer carries acctId, and reading it as the line number put an account id on the home
     * screen instead of the number the line actually is.
     */
    private val NUMBER_KEYS = listOf("servNumber", "msisdn", "serviceNumber")

    /** The keys a portal response uses for the account holder's name. */
    private val NAME_KEYS = listOf("subscriberName", "custName", "customerName", "subscriberArabicName", "nameAr", "name")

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

    /** A mobile number the portal sent as 10 digits becomes the 11 digits the account shows. */
    private fun normaliseNumber(raw: String?): String? {
        val digits = raw?.filter { it.isDigit() } ?: return null
        if (digits.length !in 8..15) return null
        return if (digits.length == 10 && digits.startsWith("1")) "0$digits" else digits
    }

    /** The first of [keys] a JSON object carries, as a number the account screen can show. */
    private fun JSONObject.numberIn(keys: List<String>): String? {
        for (k in keys) normaliseNumber(str(k))?.let { return it }
        return null
    }

    /** A response's body first, then the response itself: the portal nests some fields and not others. */
    private fun JSONObject.withBody(): List<JSONObject> = listOfNotNull(optJSONObject("body"), this)

    /**
     * The line the portal's own last requests were about. Reading it from the request the page sent
     * (or from the answer's own number field) is what keeps the app on the line the user switched to
     * instead of always showing the first line of the account.
     */
    private fun activeNumber(items: List<Captured>): String? {
        // 1. The number the page itself put in its most recent request.
        for (c in items.asReversed()) {
            if (c.requestBody.isBlank()) continue
            val body = obj(c.requestBody) ?: continue
            for (holder in body.withBody()) holder.numberIn(NUMBER_KEYS)?.let { return it }
        }
        // 2. The number the portal answered about.
        for (c in items.asReversed()) {
            if (c.status != 200) continue
            val root = obj(c.body) ?: continue
            for (holder in root.withBody()) holder.numberIn(NUMBER_KEYS)?.let { return it }
        }
        return null
    }

    /** The account holder's name, from whichever of the portal's answers carried it. */
    private fun subscriberName(items: List<Captured>): String? {
        for (c in items.asReversed()) {
            if (c.status != 200) continue
            val root = obj(c.body) ?: continue
            for (holder in root.withBody()) {
                for (k in NAME_KEYS) {
                    val v = holder.str(k)?.trim()?.takeIf { it.length in 2..60 && it.any { ch -> ch.isLetter() } }
                    if (v != null) return v
                }
            }
        }
        return null
    }

    /**
     * The unit the tab's numbers are in. The portal sometimes names it, and when it does not, the
     * tab's own name is the only evidence there is; it is kept as the portal wrote it.
     */
    private fun measureUnit(t: JSONObject, tabName: String?, total: Double): String? {
        val named = t.str("measureUnit") ?: t.str("unitName") ?: t.str("unit") ?: t.str("measure")
        if (named != null) return named
        val name = tabName?.lowercase().orEmpty()
        return when {
            // A data tab that does not name its unit: a total of a thousand or more cannot be
            // gigabytes, so it is read as megabytes instead of being shown as "1200 GB".
            name.contains("internet") || name.contains("data") || name.contains("gb") ->
                if (total >= 1024.0) "MB" else "GB"
            name.contains("minute") || name.contains("voice") || name.contains("minutes") -> "Min"
            name.contains("sms") || name.contains("message") -> "SMS"
            name.contains("unit") -> null
            else -> null
        }
    }

    /** The latest answer for [suffix] that the portal accepted, or null. */
    private fun accepted(items: List<Captured>, suffix: String): JSONObject? {
        val c = latest(items, suffix) ?: return null
        val root = obj(c.body) ?: return null
        if (root.optJSONObject("header")?.optString("retCode") != "0") return null
        // A refusal carries the code alone; an account's own answer carries a body.
        if (!root.has("body") || root.isNull("body")) return null
        return root
    }

    /** The bill a postpaid or landline account owes, from whichever of the portal's bill answers carried it. */
    private fun billInfo(items: List<Captured>): BillInfo? {
        for (suffix in BILL_ENDPOINTS) {
            val root = accepted(items, suffix) ?: continue
            for (holder in root.withBody()) {
                val amount = holder.num("amountDue") ?: holder.num("dueAmount")
                    ?: holder.num("billAmount") ?: holder.num("totalAmount")
                val due = holder.long("dueDate") ?: holder.long("paymentDueDate") ?: holder.long("billDueDate")
                if (amount == null && due == null) continue
                return BillInfo((amount ?: 0.0) / MONEY, due, holder.str("billStatus") ?: holder.str("status"))
            }
        }
        return null
    }

    /**
     * Whether these answers already carry the account's own data, which is the question the sign-in
     * flow asks on every page event. It checks the exact same four acceptance predicates [parse]
     * uses without allocating lists or sorting recharges on every page tick.
     */
    fun hasData(items: List<Captured>): Boolean =
        accepted(items, "queryBalance") != null ||
            accepted(items, "queryFreeUnit") != null ||
            accepted(items, "getSubscribedOfferings") != null ||
            billInfo(items) != null

    /**
     * Returns null only when the portal accepted nothing at all. A landline, a postpaid line and a
     * OneLine account may never answer queryFreeUnit: waiting for it stalled those accounts at
     * "signed in, no account data" while the answers that did arrive were enough to show them.
     */
    fun parse(items: List<Captured>): LineData? {
        val balance = accepted(items, "queryBalance")
        val units = accepted(items, "queryFreeUnit")
        val offerings = accepted(items, "getSubscribedOfferings")
        val bill = billInfo(items)
        if (balance == null && units == null && offerings == null && bill == null) return null

        val balanceEgp = balance?.optJSONObject("body")?.arrayOrNull("balanceInfo")?.optJSONObject(0)?.num("totalAmount")?.div(MONEY)

        val tabs = ArrayList<UnitTab>()
        val unitArray = units?.optJSONArray("body")
        if (unitArray != null) for (i in 0 until unitArray.length()) {
            val t = unitArray.optJSONObject(i) ?: continue
            val total = t.num("total") ?: continue
            val used = t.num("used") ?: continue
            val remain = t.num("remain") ?: (total - used)
            val name = t.str("tabName") ?: "Usage"
            tabs += UnitTab(name, t.str("offerName"), total, used, remain, t.long("expireTime"), measureUnit(t, name, total))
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
        if (offerings != null) {
            val list = offerings.optJSONObject("body")?.arrayOrNull("offeringList") ?: offerings.arrayOrNull("offeringList")
            if (list != null) for (i in 0 until list.length()) {
                val o = list.optJSONObject(i) ?: continue
                val ar = o.str("offerArName") ?: o.str("offerArabicName")
                if (o.optBoolean("main", false) && plan == null) {
                    plan = Plan(
                        o.str("offerEnName") ?: o.str("offerName") ?: "Plan",
                        o.long("renewalDate"),
                        o.num("remainingDaysForRenewal")?.toInt(),
                        ar,
                    )
                } else if (o.optBoolean("addOn", false)) {
                    val price = o.num("price")?.div(MONEY)?.takeIf { it > 0.0 }
                    addOns += AddOn(o.str("offerEnName") ?: o.str("offerName") ?: "Add-on", o.long("expiryDate"), price, ar)
                }
            }
        }
        val lineArray = latest(items, "getAssociatedLines")?.let { obj(it.body) }?.optJSONObject("body")?.arrayOrNull("AssociatedNumbers")
        val lines = ArrayList<LineRef>()
        if (lineArray != null) for (i in 0 until lineArray.length()) {
            val serv = lineArray.optJSONObject(i)?.str("servNumber") ?: continue
            lines += LineRef(normaliseNumber(serv) ?: serv)
        }
        val active = activeNumber(items) ?: lines.firstOrNull()?.number
        return LineData(
            number = active,
            plan = plan,
            balanceEgp = balanceEgp,
            units = tabs,
            recharges = recharges,
            addOns = addOns,
            lineCount = lines.size.coerceAtLeast(1),
            lines = lines,
            subscriberName = subscriberName(items),
            bill = bill,
        )
    }
}
