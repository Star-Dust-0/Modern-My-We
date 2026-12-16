package com.stardust.modernmywe.data

data class Cycle(val day: Int, val length: Int, val startLabel: String, val endLabel: String) {
    val daysLeft: Int get() = length - day
}

data class Allowance(val used: Double, val total: Double, val unit: String) {
    val left: Double get() = total - used
    val fractionUsed: Float get() = (used / total).toFloat().coerceIn(0f, 1f)
}

data class AppUse(val name: String, val gb: Double)

data class AddOn(val name: String, val leftGb: Double, val expires: String)

data class Bill(val amountEgp: Double, val due: String, val autopay: Boolean)

data class LineData(
    val number: String,
    val operator: String,
    val plan: String,
    val lineCount: Int,
    val cycle: Cycle,
    val data: Allowance,
    val avgGbPerDay: Double,
    val last15Days: List<Double>,
    val minutes: Allowance,
    val messages: Allowance,
    val intlMinutes: Allowance,
    val bill: Bill,
    val addOn: AddOn?,
    val topApps: List<AppUse>,
)
