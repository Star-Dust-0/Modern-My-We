package com.stardust.modernmywe.data

/** One consumption tab returned by the portal. [name] is the tab's own name, never assumed. */
data class UnitTab(
    val name: String,
    val offeringName: String?,
    val total: Double,
    val used: Double,
    val remain: Double,
    val expireMillis: Long?,
) {
    val fractionUsed: Float get() = if (total <= 0.0) 0f else (used / total).toFloat().coerceIn(0f, 1f)
}

data class Recharge(val amountEgp: Double, val atMillis: Long, val balanceAfterEgp: Double?)

data class AddOn(val name: String, val expiryMillis: Long?, val priceEgp: Double?)

data class Plan(val name: String, val renewalMillis: Long?, val daysToRenewal: Int?)

/** One line the portal reports on this account. */
data class LineRef(val number: String)

data class LineData(
    val number: String?,
    val plan: Plan?,
    val balanceEgp: Double?,
    val units: List<UnitTab>,
    val recharges: List<Recharge>,
    val addOns: List<AddOn> = emptyList(),
    val lineCount: Int = 1,
    val lines: List<LineRef> = emptyList(),
)
