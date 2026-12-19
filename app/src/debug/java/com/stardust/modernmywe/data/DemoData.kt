package com.stardust.modernmywe.data

/**
 * Debug only: sample values with the same shape the portal returns, so the layouts can be captured
 * without a live account. The number and the amounts are placeholders, never a real line.
 */
object DemoData {
    val line = LineData(
        number = "01551234567",
        plan = Plan("WE Space 140GB", 1798754400000L, 28, "وي سبيس ١٤٠ جيجا"),
        balanceEgp = 1.20,
        units = listOf(
            UnitTab("Internet", "WE Space 140GB", 140.0, 14.6, 125.4, 1798754400000L, "GB"),
            UnitTab("Minutes", "WE Space 140GB", 3000.0, 33.0, 2967.0, 1798754400000L, "Min"),
            UnitTab("SMS", "WE Space 140GB", 300.0, 0.0, 300.0, 1798754400000L, "SMS"),
        ),
        recharges = listOf(
            Recharge(50.0, 1797262880000L, 51.20),
            Recharge(20.0, 1794843680000L, 21.20),
            Recharge(30.0, 1792514480000L, 31.20),
        ),
        addOns = listOf(
            AddOn("Extra data 10GB", 1797522082000L, 10.0, "داتا إضافية ١٠ جيجا"),
            AddOn("Social bundle", 1797608482000L, null, "باقة السوشيال"),
        ),
        lineCount = 2,
        lines = listOf(LineRef("01551234567"), LineRef("01559998888")),
        subscriberName = "Mohamed Elnaggar",
    )
}
