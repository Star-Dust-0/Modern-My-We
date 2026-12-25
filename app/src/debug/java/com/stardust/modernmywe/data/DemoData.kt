package com.stardust.modernmywe.data

/**
 * Debug only: sample values with the same shape the portal returns, so the layouts can be captured
 * without a live account. Every value here is invented: the number, the name, the plan, the usage,
 * the balance and the dates. Nothing in it comes from a real line.
 */
object DemoData {
    val line = LineData(
        number = "01500000000",
        plan = Plan("WE Space 100GB", 1806444000000L, 28, "وي سبيس ١٠٠ جيجا"),
        balanceEgp = 42.75,
        units = listOf(
            UnitTab("Internet", "WE Space 100GB", 100.0, 30.0, 70.0, 1806444000000L, "GB"),
            UnitTab("Minutes", "WE Space 100GB", 1500.0, 200.0, 1300.0, 1806444000000L, "Min"),
            UnitTab("SMS", "WE Space 100GB", 200.0, 12.0, 188.0, 1806444000000L, "SMS"),
        ),
        recharges = listOf(
            Recharge(50.0, 1799964000000L, 51.20),
            Recharge(20.0, 1803074400000L, 21.20),
            Recharge(30.0, 1804629600000L, 31.20),
        ),
        addOns = listOf(
            AddOn("Extra data 10GB", 1801778400000L, 10.0, "داتا إضافية ١٠ جيجا"),
            AddOn("Social bundle", 1803074400000L, null, "باقة السوشيال"),
        ),
        lineCount = 2,
        lines = listOf(LineRef("01500000000"), LineRef("01511111111")),
        subscriberName = "Ahmed Mostafa",
        // A bill, so the card that shows one is in the captured screens too.
        bill = BillInfo(amountDueEgp = 275.50, dueDateMillis = 1805925600000L, status = "UNPAID"),
    )
}
