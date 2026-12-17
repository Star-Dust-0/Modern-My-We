package com.stardust.modernmywe.data

/**
 * Debug only: sample values with the same shape the portal returns, so the layouts can be captured
 * without a live account. The number and the amounts are placeholders, never a real line.
 */
object DemoData {
    val line = LineData(
        number = "01500000000",
        plan = Plan("12 PT", 1798754400000L, 16),
        balanceEgp = 34.2218,
        units = listOf(UnitTab("Units", "Free Units offer for minutes and Internet", 500.0, 69.0, 431.0, null)),
        recharges = listOf(Recharge(45.0, 1797262880000L, 34.2218)),
        addOns = listOf(AddOn("Free Units offer for minutes and Internet", 1797522082000L, null)),
    )
}
