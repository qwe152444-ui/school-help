package com.schoolhelp.app.feature.electricity.data

import com.schoolhelp.app.core.common.DateBoundaries
import java.util.concurrent.TimeUnit

/**
 * 历史用电量/趋势图表要用到的纯计算逻辑——和 Room/Compose 完全解耦，方便单元测试覆盖
 * 边界情况（数据缺口、跨天归并、充值导致余额上升等），不需要设备或数据库就能验证。
 *
 * 真实数据是稀疏的查询快照（后台每 6 小时同步一次 + 用户手动查询），不是每小时一条，
 * 所以"热力图"这种需要按小时密度的图表会因为大部分格子没数据而显得很空、容易误导人，
 * 这里只做"余额趋势折线"和"每日用电量柱状"两种和实际数据密度相符的图表。
 */
object ElectricityUsageCalculator {

    private val DAY_MILLIS = TimeUnit.DAYS.toMillis(1)

    data class BalancePoint(val fetchedAtMillis: Long, val balanceYuan: Double)

    /**
     * @param hasRecharge 当天的余额比上一次有数据的那天更高时为 true——说明期间发生过充值，
     *   这种情况下无法从净余额变化反推真实用电量（充值和用电互相抵消），所以把 usageYuan
     *   钳制为 0，不编造一个看起来合理但实际不对的数字。
     */
    data class DailyUsage(val dayStartMillis: Long, val usageYuan: Double, val hasRecharge: Boolean)

    /** 只保留最近 N 天内（含当天）的点，按时间升序排好，用于画趋势折线图。 */
    fun filterLastNDays(points: List<BalancePoint>, lastNDays: Int, nowMillis: Long): List<BalancePoint> {
        val cutoff = DateBoundaries.startOfTodayMillis(nowMillis) - (lastNDays - 1) * DAY_MILLIS
        return points.filter { it.fetchedAtMillis >= cutoff }.sortedBy { it.fetchedAtMillis }
    }

    /**
     * 按天聚合出每日用电量。每天的"用电"定义为：当天最后一条快照的余额，减去
     * 最近一个有数据的更早的那天（不一定是昨天——数据可能有缺口）的余额。
     * 只有存在更早的基准数据时才会给出当天的用电量，没有基准（比如第一天数据、
     * 或者范围外没有更早的数据）的那一天不会出现在结果里，不编造数值。
     */
    fun computeDailyUsage(points: List<BalancePoint>, lastNDays: Int, nowMillis: Long): List<DailyUsage> {
        if (points.isEmpty()) return emptyList()

        // 每天只保留最新一条快照作为当天的代表余额。
        val latestPerDay: Map<Long, Double> = points
            .groupBy { DateBoundaries.startOfTodayMillis(it.fetchedAtMillis) }
            .mapValues { (_, dayPoints) -> dayPoints.maxBy { it.fetchedAtMillis }.balanceYuan }

        val sortedDays = latestPerDay.keys.sorted()
        val todayStart = DateBoundaries.startOfTodayMillis(nowMillis)
        val rangeStart = todayStart - (lastNDays - 1) * DAY_MILLIS

        val result = mutableListOf<DailyUsage>()
        var day = rangeStart
        while (day <= todayStart) {
            val currentBalance = latestPerDay[day]
            val baselineDay = sortedDays.lastOrNull { it < day }
            if (currentBalance != null && baselineDay != null) {
                val baselineBalance = latestPerDay[baselineDay]!!
                val diff = baselineBalance - currentBalance
                result.add(
                    DailyUsage(
                        dayStartMillis = day,
                        usageYuan = diff.coerceAtLeast(0.0),
                        hasRecharge = diff < 0,
                    ),
                )
            }
            day += DAY_MILLIS
        }
        return result
    }
}
