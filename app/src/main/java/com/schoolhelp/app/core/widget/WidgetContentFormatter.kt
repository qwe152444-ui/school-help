package com.schoolhelp.app.core.widget

import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.isActiveInWeek

/**
 * 桌面小组件内容格式化——纯函数，刻意和 Glance/Compose 完全解耦，方便在没有设备/模拟器
 * 的情况下用普通单元测试覆盖真实的筛选/排序/截断逻辑。小组件的 Compose 布局代码只管
 * 把这里算好的结果画出来，不重复判断逻辑。
 */
object WidgetContentFormatter {

    data class CourseLine(val periodLabel: String, val name: String, val location: String)

    /**
     * @return 今日课程（按当前周过滤 + 按节次排序 + 截断到 [maxItems] 条）和"是否还有更多未显示"标记。
     */
    fun todaysCourseLines(
        courses: List<CourseEntity>,
        todayDayOfWeek: Int,
        weekNumber: Int,
        maxItems: Int,
    ): Pair<List<CourseLine>, Boolean> {
        val todays = courses
            .filter { it.dayOfWeek == todayDayOfWeek && it.isActiveInWeek(weekNumber) }
            .sortedBy { it.startPeriod }
        val limited = todays.take(maxItems).map {
            CourseLine(periodLabel = "${it.startPeriod}-${it.endPeriod}节", name = it.name, location = it.location)
        }
        return limited to (todays.size > maxItems)
    }

    /** 没有查询过数据时显示占位符，不编造一个数字。 */
    fun balanceText(balanceYuan: Double?): String = balanceYuan?.let { "%.2f 元".format(it) } ?: "--"

    /** 和 [com.schoolhelp.app.feature.electricity.ui.ElectricityUiState.isLowBalance] 保持完全一致的判断规则：
     * 严格小于阈值才算低，且没有数据时永远不算低（不编造一个"低余额"的误导性提醒）。 */
    fun isLowBalance(balanceYuan: Double?, threshold: Double): Boolean =
        (balanceYuan ?: Double.MAX_VALUE) < threshold
}
