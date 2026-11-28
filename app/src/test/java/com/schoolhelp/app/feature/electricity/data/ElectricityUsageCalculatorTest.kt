package com.schoolhelp.app.feature.electricity.data

import com.schoolhelp.app.core.common.DateBoundaries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class ElectricityUsageCalculatorTest {

    /**
     * "第 N 天"的锚点必须按本地时区零点对齐，不能裸算 `days * 86400000`——那是 UTC 对齐的，
     * 而被测函数内部用 Calendar（本地时区）判断"属于哪一天"，两套"天"概念不对齐时，
     * 加几个小时就会意外跨到被测函数认为的下一天，这是本测试文件最初版本踩过的真实坑。
     */
    private fun daysToMillis(days: Long) = DateBoundaries.startOfTodayMillis(0L) + days * TimeUnit.DAYS.toMillis(1)
    private fun point(day: Long, balance: Double) =
        ElectricityUsageCalculator.BalancePoint(fetchedAtMillis = daysToMillis(day), balanceYuan = balance)
    /** 同一天内不同时刻的快照——用小时偏移区分"当天早上"和"当天晚上"，不能用同一个 millis，
     * 否则没法验证"同一天只取最新一条"这个行为。 */
    private fun pointAtHour(day: Long, hour: Long, balance: Double) =
        ElectricityUsageCalculator.BalancePoint(fetchedAtMillis = daysToMillis(day) + TimeUnit.HOURS.toMillis(hour), balanceYuan = balance)

    // ---- filterLastNDays ----

    @Test
    fun `point exactly at the cutoff day is included`() {
        val now = daysToMillis(100)
        val points = listOf(point(94, 50.0)) // 最近7天 = day94~day100，day94 是最早的边界
        val result = ElectricityUsageCalculator.filterLastNDays(points, lastNDays = 7, nowMillis = now)
        assertEquals(1, result.size)
    }

    @Test
    fun `point one day before the cutoff is excluded`() {
        val now = daysToMillis(100)
        val points = listOf(point(93, 50.0)) // day94 是边界，day93 应该被排除
        val result = ElectricityUsageCalculator.filterLastNDays(points, lastNDays = 7, nowMillis = now)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `filter keeps points sorted ascending by time`() {
        val now = daysToMillis(100)
        val points = listOf(point(95, 10.0), point(96, 30.0), point(99, 5.0))
        val result = ElectricityUsageCalculator.filterLastNDays(points, lastNDays = 7, nowMillis = now)
        // 直接比较 daysToMillis() 算出来的毫秒值，不要用裸除法反推"第几天"——daysToMillis 的基准点
        // 本身带本地时区零点偏移，不是 86400000 的整数倍，反推会固定偏移错 1 天。
        assertEquals(listOf(daysToMillis(95), daysToMillis(96), daysToMillis(99)), result.map { it.fetchedAtMillis })
    }

    // ---- computeDailyUsage ----

    @Test
    fun `no data at all yields an empty list, never fabricated`() {
        val result = ElectricityUsageCalculator.computeDailyUsage(emptyList(), lastNDays = 7, nowMillis = daysToMillis(100))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `a single day of data has no baseline so no usage is computed`() {
        val points = listOf(point(100, 50.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertTrue(result.isEmpty())
    }

    @Test
    fun `two consecutive days with decreasing balance gives the correct usage`() {
        val points = listOf(point(99, 50.0), point(100, 45.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertEquals(1, result.size)
        assertEquals(5.0, result[0].usageYuan, 0.0001)
        assertEquals(false, result[0].hasRecharge)
    }

    @Test
    fun `a gap of several days still finds the nearest earlier day as baseline`() {
        val points = listOf(point(95, 60.0), point(100, 40.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertEquals(1, result.size)
        assertEquals(20.0, result[0].usageYuan, 0.0001)
    }

    @Test
    fun `a balance increase is a recharge, clamped to zero usage not negative`() {
        val points = listOf(point(99, 20.0), point(100, 70.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertEquals(1, result.size)
        assertEquals(0.0, result[0].usageYuan, 0.0001)
        assertEquals(true, result[0].hasRecharge)
    }

    @Test
    fun `multiple snapshots on the same day only the latest one counts`() {
        val points = listOf(
            point(99, 50.0),
            pointAtHour(100, 8, 48.0), // 当天早上
            pointAtHour(100, 20, 44.0), // 当天晚上，应该用这条
        )
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertEquals(1, result.size)
        assertEquals(6.0, result[0].usageYuan, 0.0001)
    }

    @Test
    fun `three consecutive days each produce their own usage entry`() {
        val points = listOf(point(98, 90.0), point(99, 80.0), point(100, 65.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        assertEquals(2, result.size)
        assertEquals(10.0, result[0].usageYuan, 0.0001) // 98 -> 99
        assertEquals(15.0, result[1].usageYuan, 0.0001) // 99 -> 100
    }

    @Test
    fun `a day finds its baseline even when that baseline day is outside the display range`() {
        val points = listOf(point(50, 90.0), point(99, 80.0), point(100, 65.0))
        val result = ElectricityUsageCalculator.computeDailyUsage(points, lastNDays = 7, nowMillis = daysToMillis(100))
        // day99 在展示范围内（最近7天=day94~100）且能找到 baseline（day50，即使它本身不在展示范围内也无妨——
        // 这正是"数据有缺口时，用电量记在下一次有数据的那天"的设计意图），所以 day99 和 day100 都应该出现。
        assertEquals(2, result.size)
        assertEquals(daysToMillis(99), result[0].dayStartMillis)
        assertEquals(10.0, result[0].usageYuan, 0.0001) // 90 - 80
        assertEquals(daysToMillis(100), result[1].dayStartMillis)
        assertEquals(15.0, result[1].usageYuan, 0.0001) // 80 - 65
    }
}
