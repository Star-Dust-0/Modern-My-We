package com.stardust.modernmywe.data

import androidx.compose.runtime.Immutable

/** One consumption tab returned by the portal. [name] is the tab's own name, never assumed. */
@Immutable
data class UnitTab(
    val name: String,
    val offeringName: String?,
    val total: Double,
    val used: Double,
    val remain: Double,
    val expireMillis: Long?,
    /** The unit the portal's own numbers are in, when it named one. */
    val measureUnit: String? = null,
) {
    val fractionUsed: Float get() = if (total <= 0.0) 0f else (used / total).toFloat().coerceIn(0f, 1f)
    val fractionRemaining: Float get() = if (total <= 0.0) 0f else (remain / total).toFloat().coerceIn(0f, 1f)
}

@Immutable
data class Recharge(val amountEgp: Double, val atMillis: Long, val balanceAfterEgp: Double?)

@Immutable
data class AddOn(
    val name: String,
    val expiryMillis: Long?,
    val priceEgp: Double?,
    /** The portal's own Arabic name, when it sent one. */
    val nameAr: String? = null,
)

@Immutable
data class Plan(
    val name: String,
    val renewalMillis: Long?,
    val daysToRenewal: Int?,
    /** The portal's own Arabic name, when it sent one. */
    val nameAr: String? = null,
)

/** One line the portal reports on this account. */
@Immutable
data class LineRef(val number: String)

/** The bill a postpaid or landline account owes, when the portal reports one. */
@Immutable
data class BillInfo(val amountDueEgp: Double, val dueDateMillis: Long?, val status: String? = null)

@Immutable
data class LineData(
    val number: String?,
    val plan: Plan?,
    val balanceEgp: Double?,
    val units: List<UnitTab>,
    val recharges: List<Recharge>,
    val addOns: List<AddOn> = emptyList(),
    val lineCount: Int = 1,
    val lines: List<LineRef> = emptyList(),
    /** The account holder's name, when a portal response carried it. */
    val subscriberName: String? = null,
    /** The bill a postpaid or landline account owes; null when the portal sent none. */
    val bill: BillInfo? = null,
)
