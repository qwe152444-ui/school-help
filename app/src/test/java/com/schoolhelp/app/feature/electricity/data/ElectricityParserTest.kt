package com.schoolhelp.app.feature.electricity.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 对照 电费查询接口说明.md 第 3 节的真实样例和随附 查电费.py 的 balance_of()，
 * 确保 Kotlin 端的正则提取规则和参考实现一致。
 */
class ElectricityParserTest {

    @Test
    fun `extracts balance from the documented real response message`() {
        val msg = "房间当当前剩余电量50.16"
        assertEquals(50.16, ElectricityParser.extractBalance(msg)!!, 0.001)
    }

    @Test
    fun `falls back to the 度 suffix pattern when the primary pattern misses`() {
        val msg = "当前剩余49.41度"
        assertEquals(49.41, ElectricityParser.extractBalance(msg)!!, 0.001)
    }

    @Test
    fun `returns null when the message carries no numeric balance`() {
        val msg = "无法获取房间信息"
        assertNull(ElectricityParser.extractBalance(msg))
    }
}
