package com.schoolhelp.app.feature.electricity.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** 热力网格的4阶强调色深浅分级——纯函数，按用电量相对当天展示范围内最大值分四档。 */
class ElectricityHeatLevelTest {

    @Test
    fun `zero usage is level 0`() {
        assertEquals(0, ElectricityHeatLevel.classify(usageYuan = 0.0, maxUsageYuan = 10.0))
    }

    @Test
    fun `max usage is level 3, the highest`() {
        assertEquals(3, ElectricityHeatLevel.classify(usageYuan = 10.0, maxUsageYuan = 10.0))
    }

    @Test
    fun `quarter of max is level 1`() {
        assertEquals(1, ElectricityHeatLevel.classify(usageYuan = 2.5, maxUsageYuan = 10.0))
    }

    @Test
    fun `half of max is level 2`() {
        assertEquals(2, ElectricityHeatLevel.classify(usageYuan = 5.0, maxUsageYuan = 10.0))
    }

    @Test
    fun `max usage is zero, meaning no variation, everything is level 0 not a divide-by-zero crash`() {
        assertEquals(0, ElectricityHeatLevel.classify(usageYuan = 0.0, maxUsageYuan = 0.0))
    }
}
