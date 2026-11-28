package com.schoolhelp.app.core.widget

import android.content.Context
import android.content.Intent
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.schoolhelp.app.MainActivity
import com.schoolhelp.app.SchoolHelpApp
import com.schoolhelp.app.core.common.DateBoundaries
import com.schoolhelp.app.feature.schedule.data.WeekCalculator
import kotlinx.coroutines.flow.first

/** 小尺寸（约2x2）——只显示电费余额；大尺寸（约4x2）——电费余额 + 今日课程列表。 */
private val SIZE_SMALL = DpSize(110.dp, 110.dp)
private val SIZE_LARGE = DpSize(250.dp, 150.dp)
private const val MAX_COURSES_IN_LARGE = 4

/**
 * 桌面小组件——跟随 App 当前激活的课表分组和当前选的主题/深浅模式。
 *
 * 数据更新策略："跟数据库实时联动"在 Glance 里的现实做法是：Repository 层在关键写操作
 * （电费刷新成功、课程增删/导入、切换课表分组、改主题）后显式调用一次 [WidgetUpdater]，
 * 不是让小组件常驻后台轮询数据库——那样既耗电也不是 Glance 推荐的模式。所以"实时"准确
 * 来说是"App 内任何相关操作发生的那一刻，小组件立刻跟着刷新"，不是小组件自己定时查询。
 */
class SchoolHelpWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Responsive(setOf(SIZE_SMALL, SIZE_LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as SchoolHelpApp).container

        val dormConfig = container.electricityConfigRepository.observeDormConfig().first()
        val threshold = container.electricityConfigRepository.observeLowBalanceThreshold().first()
        val latest = container.electricityRepository.observeLatest(dormConfig).first()

        val activeGroupId = container.scheduleGroupRepository.observeActiveGroupId().first()
        val groups = container.scheduleGroupRepository.observeGroups().first()
        val activeGroup = groups.firstOrNull { it.id == activeGroupId }
        val courses = container.scheduleRepository.observeCourses(activeGroupId).first()

        val now = System.currentTimeMillis()
        val weekNumber = activeGroup?.semesterStartMillis?.let { WeekCalculator.computeWeekNumber(it, now) } ?: 1
        val todayDayOfWeek = DateBoundaries.isoDayOfWeek(now)

        val theme = WidgetTheme.resolve(context, container)

        // Glance 1.1.1 的 actionStartActivity<T>() 精简写法需要显式传 intent 参数，
        // 不能靠泛型推断自动生成——这里直接构造一个明确的 Intent 更保险。
        val openAppIntent = Intent(context, MainActivity::class.java)

        provideContent {
            val size = LocalSize.current
            val isCompact = size.width < SIZE_LARGE.width

            val balanceText = WidgetContentFormatter.balanceText(latest?.balanceYuan)
            val isLow = WidgetContentFormatter.isLowBalance(latest?.balanceYuan, threshold)
            val maxItems = if (isCompact) 0 else MAX_COURSES_IN_LARGE
            val (courseLines, hasMore) = WidgetContentFormatter.todaysCourseLines(
                courses = courses,
                todayDayOfWeek = todayDayOfWeek,
                weekNumber = weekNumber,
                maxItems = maxItems,
            )
            val balanceFontSize = if (isCompact) 22.sp else 26.sp

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(theme.backgroundPaper))
                    .padding(12.dp)
                    .clickable(actionStartActivity(openAppIntent)),
                contentAlignment = Alignment.TopStart,
            ) {
                Column {
                    Text(
                        text = "宿舍电费",
                        style = TextStyle(color = ColorProvider(theme.textSecondary), fontSize = 10.sp),
                    )
                    Text(
                        text = if (dormConfig.isConfigured) balanceText else "未配置",
                        style = TextStyle(
                            color = ColorProvider(if (isLow) theme.statusWarning else theme.textPrimary),
                            fontWeight = FontWeight.Bold,
                            fontSize = balanceFontSize,
                        ),
                    )

                    if (!isCompact) {
                        Text(
                            text = "今日课程",
                            style = TextStyle(color = ColorProvider(theme.textSecondary), fontSize = 10.sp),
                            modifier = GlanceModifier.padding(top = 8.dp),
                        )
                        if (courseLines.isEmpty()) {
                            Text(
                                text = "今天没有课",
                                style = TextStyle(color = ColorProvider(theme.textSecondary), fontSize = 12.sp),
                            )
                        } else {
                            courseLines.forEach { line ->
                                Text(
                                    text = "${line.periodLabel} ${line.name}",
                                    style = TextStyle(color = ColorProvider(theme.textPrimary), fontSize = 12.sp),
                                    maxLines = 1,
                                )
                            }
                            if (hasMore) {
                                Text(
                                    text = "…",
                                    style = TextStyle(color = ColorProvider(theme.textSecondary), fontSize = 12.sp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
