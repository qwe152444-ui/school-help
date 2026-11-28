package com.schoolhelp.app.feature.schedule.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme
import com.schoolhelp.app.core.designsystem.SchoolHelpType
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.isActiveInWeek

private val WEEKDAY_CN = listOf("一", "二", "三", "四", "五", "六", "日")
private const val PERIOD_COUNT = 10
private val PERIOD_ROW_HEIGHT = 48.dp
private val WEEKDAY_COLUMN_WIDTH = 36.dp

/**
 * 周课表网格——参考拾光课程表"周视图"的核心体验：
 * 左边一列节次编号，上面一行星期，课程块按 startPeriod..endPeriod 纵向占格。
 * 长按调整位置/高度留作后续迭代，这里先把"按周过滤 + 网格呈现"这个核心功能做对。
 */
@Composable
fun WeekScheduleGrid(
    courses: List<CourseEntity>,
    weekNumber: Int,
    modifier: Modifier = Modifier,
    onCourseClick: (CourseEntity) -> Unit = {},
) {
    val theme = LocalSchoolHelpTheme.current
    val coursesThisWeek = courses.filter { it.isActiveInWeek(weekNumber) }

    Column(modifier = modifier.fillMaxWidth()) {
        // 星期表头
        Row(Modifier.fillMaxWidth()) {
            Box(Modifier.width(WEEKDAY_COLUMN_WIDTH))
            WEEKDAY_CN.forEach { label ->
                Box(Modifier.weight(1f), contentAlignment = androidx.compose.ui.Alignment.Center) {
                    Text(label, style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(theme.borderSubtle))

        Row(Modifier.fillMaxWidth()) {
            // 节次编号列
            Column(Modifier.width(WEEKDAY_COLUMN_WIDTH)) {
                for (period in 1..PERIOD_COUNT) {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(PERIOD_ROW_HEIGHT),
                        contentAlignment = androidx.compose.ui.Alignment.Center,
                    ) {
                        Text("$period", style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
                    }
                }
            }

            // 七个工作日的列，每列内部用 Box 绝对定位叠放课程块
            for (day in 1..7) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(PERIOD_ROW_HEIGHT * PERIOD_COUNT)
                        .border(androidx.compose.foundation.BorderStroke(0.5.dp, theme.borderSubtle)),
                ) {
                    coursesThisWeek.filter { it.dayOfWeek == day }.forEach { course ->
                        val top = PERIOD_ROW_HEIGHT * (course.startPeriod - 1)
                        val span = (course.endPeriod - course.startPeriod + 1).coerceAtLeast(1)
                        val height = PERIOD_ROW_HEIGHT * span
                        Box(
                            modifier = Modifier
                                .padding(top = top, start = 2.dp, end = 2.dp)
                                .height(height)
                                .fillMaxWidth()
                                .padding(vertical = 1.dp)
                                .background(parseColorOrDefault(course.colorHex))
                                .clickable { onCourseClick(course) }
                                .padding(4.dp),
                        ) {
                            Column {
                                Text(
                                    course.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                )
                                if (course.location.isNotBlank()) {
                                    Text(course.location, color = Color.White, fontSize = 9.sp, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseColorOrDefault(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: Exception) {
    Color(0xFF161616)
}
