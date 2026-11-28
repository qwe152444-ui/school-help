package com.schoolhelp.app.feature.electricity.data

/**
 * 电费遥测指标——日均消耗、预计可用天数，复用 [ElectricityUsageCalculator.DailyUsage]
 * 的输出，不重复实现"按天聚合"逻辑。两个方法都返回 null 而不是编造一个数字：
 * 数据不够、或者发生过充值导致无法估算时，调用方应该展示占位符而不是假数字。
 */
object ElectricityTelemetry {

    /**
     * 日均消耗——只用没有发生充值的那些天的用电量求平均。发生过充值的那天，
     * usageYuan 已经被钳制成 0（因为充值和用电互相抵消，算不出真实用电量），
     * 如果混进平均值会把日均消耗错误地拉低，所以这里排除掉。
     * @return null 表示没有任何可用的非充值天数据。
     */
    fun averageDailyUsage(dailyUsage: List<ElectricityUsageCalculator.DailyUsage>): Double? {
        val usableDays = dailyUsage.filterNot { it.hasRecharge }
        if (usableDays.isEmpty()) return null
        return usableDays.sumOf { it.usageYuan } / usableDays.size
    }

    /**
     * 预计可用天数 = 当前余额 / 日均消耗。两个输入任一缺失、或日均消耗为 0（会导致
     * 除零）时返回 null，不编造一个无穷大或崩溃的结果。
     */
    fun estimatedDaysRemaining(currentBalance: Double?, avgDailyUsage: Double?): Double? {
        if (currentBalance == null || avgDailyUsage == null || avgDailyUsage <= 0.0) return null
        return (currentBalance / avgDailyUsage).coerceAtLeast(0.0)
    }
}
