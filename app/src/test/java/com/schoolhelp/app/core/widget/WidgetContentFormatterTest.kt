package com.schoolhelp.app.core.widget

import com.schoolhelp.app.feature.schedule.data.CourseEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 桌面小组件内容格式化——纯函数，和 Glance/Android 框架完全解耦，不需要设备或模拟器
 * 就能验证"今日课程怎么筛选排序限数量""余额文案怎么格式化"这些真正有逻辑的部分。
 * Glance 组件代码本身（Compose 布局、ColorProvider）不在这里测，那部分直接走编译验证。
 */
class WidgetContentFormatterTest {

    private fun course(day: Int, start: Int, end: Int, weeks: String = "1,2,3,4,5", name: String = "课程") = CourseEntity(
        name = name,
        location = "A101",
        dayOfWeek = day,
        startPeriod = start,
        endPeriod = end,
        weeks = weeks,
        createdAtMillis = 0,
    )

    // ---- todaysCourseLines ----

    @Test
    fun `no courses today yields empty list and no overflow flag`() {
        val courses = listOf(course(day = 2, start = 1, end = 2))
        val (lines, hasMore) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 3)
        assertTrue(lines.isEmpty())
        assertFalse(hasMore)
    }

    @Test
    fun `a course on a different weekday is excluded`() {
        val courses = listOf(course(day = 3, start = 1, end = 2))
        val (lines, _) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 3)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun `a course not active in the current week is excluded even on the right weekday`() {
        val courses = listOf(course(day = 1, start = 1, end = 2, weeks = "1,2,3"))
        val (lines, _) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 10, maxItems = 3)
        assertTrue(lines.isEmpty())
    }

    @Test
    fun `courses are sorted by start period not insertion order`() {
        val courses = listOf(
            course(day = 1, start = 5, end = 6, name = "下午课"),
            course(day = 1, start = 1, end = 2, name = "上午课"),
        )
        val (lines, _) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 3)
        assertEquals(listOf("上午课", "下午课"), lines.map { it.name })
    }

    @Test
    fun `more courses than maxItems are truncated and flagged`() {
        val courses = (1..5).map { course(day = 1, start = it, end = it, name = "课$it") }
        val (lines, hasMore) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 2)
        assertEquals(2, lines.size)
        assertEquals(listOf("课1", "课2"), lines.map { it.name })
        assertTrue(hasMore)
    }

    @Test
    fun `exactly maxItems courses are not flagged as truncated`() {
        val courses = (1..2).map { course(day = 1, start = it, end = it, name = "课$it") }
        val (lines, hasMore) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 2)
        assertEquals(2, lines.size)
        assertFalse(hasMore)
    }

    @Test
    fun `period label formats start and end period`() {
        val courses = listOf(course(day = 1, start = 3, end = 4))
        val (lines, _) = WidgetContentFormatter.todaysCourseLines(courses, todayDayOfWeek = 1, weekNumber = 1, maxItems = 3)
        assertEquals("3-4节", lines[0].periodLabel)
    }

    // ---- balanceText ----

    @Test
    fun `null balance shows a dash placeholder, never a fabricated number`() {
        assertEquals("--", WidgetContentFormatter.balanceText(null))
    }

    @Test
    fun `balance is formatted with two decimal places and unit`() {
        assertEquals("50.16 元", WidgetContentFormatter.balanceText(50.16))
    }

    // ---- isLowBalance ----

    @Test
    fun `balance below threshold is low`() {
        assertTrue(WidgetContentFormatter.isLowBalance(5.0, threshold = 10.0))
    }

    @Test
    fun `balance exactly at threshold is not low, consistent with the in-app electricity screen`() {
        assertFalse(WidgetContentFormatter.isLowBalance(10.0, threshold = 10.0))
    }

    @Test
    fun `null balance is never considered low, there is simply no data yet`() {
        assertFalse(WidgetContentFormatter.isLowBalance(null, threshold = 10.0))
    }
}
