package com.schoolhelp.app.feature.electricity.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

/**
 * 电费遥测指标——日均消耗 / 预计可用天数，纯函数，和 Room/Compose 完全解耦。
 * 复用 ElectricityUsageCalculator.DailyUsage 的输出，不重复实现"按天聚合"这件事。
 */
class ElectricityTelemetryTest {

    private fun daysToMillis(day: Long) = TimeUnit.DAYS.toMillis(day)
    private fun usage(day: Long, yuan: Double, hasRecharge: Boolean = false) =
        ElectricityUsageCalculator.DailyUsage(dayStartMillis = daysToMillis(day), usageYuan = yuan, hasRecharge = hasRecharge)

    // ---- averageDailyUsage ----

    @Test
    fun `no daily usage data at all yields null, not a fabricated zero`() {
        assertNull(ElectricityTelemetry.averageDailyUsage(emptyList()))
    }

    @Test
    fun `a single day of usage data is the average of just that one day`() {
        val result = ElectricityTelemetry.averageDailyUsage(listOf(usage(1, 5.0)))
        assertEquals(5.0, result!!, 0.0001)
    }

    @Test
    fun `multiple days average correctly`() {
        val result = ElectricityTelemetry.averageDailyUsage(listOf(usage(1, 4.0), usage(2, 6.0), usage(3, 5.0)))
        assertEquals(5.0, result!!, 0.0001)
    }

    @Test
    fun `recharge days are excluded from the average, not counted as zero usage`() {
        // 90->20 这天发生过充值，usageYuan 被钳制成 0 但不代表真实用电是0，混进平均值会把日均消耗拉低失真。
        val result = ElectricityTelemetry.averageDailyUsage(
            listOf(usage(1, 4.0), usage(2, 0.0, hasRecharge = true), usage(3, 6.0)),
        )
        assertEquals(5.0, result!!, 0.0001) // 只用 day1/day3 两天算平均，不把 day2 的 0 算进去
    }

    @Test
    fun `all days are recharge days yields null, no usable data`() {
        val result = ElectricityTelemetry.averageDailyUsage(listOf(usage(1, 0.0, hasRecharge = true)))
        assertNull(result)
    }

    // ---- estimatedDaysRemaining ----

    @Test
    fun `missing balance yields null`() {
        assertNull(ElectricityTelemetry.estimatedDaysRemaining(currentBalance = null, avgDailyUsage = 5.0))
    }

    @Test
    fun `missing average usage yields null, not a fabricated infinite number`() {
        assertNull(ElectricityTelemetry.estimatedDaysRemaining(currentBalance = 50.0, avgDailyUsage = null))
    }

    @Test
    fun `zero average usage yields null instead of a divide-by-zero crash or infinity`() {
        assertNull(ElectricityTelemetry.estimatedDaysRemaining(currentBalance = 50.0, avgDailyUsage = 0.0))
    }

    @Test
    fun `basic division gives the correct estimate`() {
        val result = ElectricityTelemetry.estimatedDaysRemaining(currentBalance = 50.0, avgDailyUsage = 5.0)
        assertEquals(10.0, result!!, 0.0001)
    }

    @Test
    fun `zero balance estimates zero days remaining, not negative`() {
        val result = ElectricityTelemetry.estimatedDaysRemaining(currentBalance = 0.0, avgDailyUsage = 5.0)
        assertEquals(0.0, result!!, 0.0001)
    }
}
