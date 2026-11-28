package com.schoolhelp.app.feature.electricity.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.common.TimeUtils
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme
import com.schoolhelp.app.core.designsystem.SchoolHelpType
import com.schoolhelp.app.feature.electricity.data.ElectricityUsageCalculator

private val CHART_HEIGHT = 160.dp

/**
 * 余额趋势折线图——Canvas 手绘，不用第三方图表库，遵循工业风设计语言：
 * 单一强调色细线、无阴影无渐变无圆角，背景只有必要的横向基线。
 * 数据点不足 2 个时不画线（没法连线），显示提示而不是空白的误导性图表。
 */
@Composable
fun BalanceTrendChart(
    points: List<ElectricityUsageCalculator.BalancePoint>,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    val accent = MaterialTheme.colorScheme.primary

    if (points.size < 2) {
        EmptyChartHint(modifier = modifier)
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
            val maxBalance = points.maxOf { it.balanceYuan }
            val minBalance = points.minOf { it.balanceYuan }
            val range = (maxBalance - minBalance).takeIf { it > 0.01 } ?: 1.0
            val minTime = points.first().fetchedAtMillis
            val maxTime = points.last().fetchedAtMillis
            val timeRange = (maxTime - minTime).takeIf { it > 0 } ?: 1L

            // 顶部和底部留一点边距，避免数据点贴边画不出来。
            val topPadding = size.height * 0.1f
            val plotHeight = size.height * 0.8f

            fun xOf(time: Long) = (time - minTime).toFloat() / timeRange * size.width
            fun yOf(balance: Double) = topPadding + (1 - ((balance - minBalance) / range)).toFloat() * plotHeight

            // 基线——只画底部一条，不做满屏网格，保持留白。
            drawLine(
                color = theme.borderSubtle,
                start = Offset(0f, topPadding + plotHeight),
                end = Offset(size.width, topPadding + plotHeight),
                strokeWidth = 1.dp.toPx(),
            )

            val path = androidx.compose.ui.graphics.Path()
            points.forEachIndexed { index, point ->
                val x = xOf(point.fetchedAtMillis)
                val y = yOf(point.balanceYuan)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = accent, style = Stroke(width = 1.5.dp.toPx()))

            points.forEach { point ->
                drawCircle(
                    color = accent,
                    radius = 2.dp.toPx(),
                    center = Offset(xOf(point.fetchedAtMillis), yOf(point.balanceYuan)),
                )
            }
        }
        ChartDateRangeLabels(points.first().fetchedAtMillis, points.last().fetchedAtMillis)
    }
}

@Composable
private fun ChartDateRangeLabels(firstMillis: Long, lastMillis: Long) {
    val theme = LocalSchoolHelpTheme.current
    androidx.compose.foundation.layout.Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
    ) {
        Text(TimeUtils.formatDateOnly(firstMillis), style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
        Text(TimeUtils.formatDateOnly(lastMillis), style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
    }
}

/**
 * 每日用电量柱状图——Canvas 手绘，每根柱子就是一天。充值导致当天无法计算真实用电量的，
 * 柱子显示为 0 且用一个小标记提示"期间有充值"，不编造数值。
 */
@Composable
fun DailyUsageChart(
    usage: List<ElectricityUsageCalculator.DailyUsage>,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    val accent = MaterialTheme.colorScheme.primary

    if (usage.isEmpty()) {
        EmptyChartHint(modifier = modifier)
        return
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(modifier = Modifier.fillMaxWidth().height(CHART_HEIGHT)) {
            val maxUsage = usage.maxOf { it.usageYuan }.takeIf { it > 0.01 } ?: 1.0
            val barAreaWidth = size.width / usage.size
            val barWidth = barAreaWidth * 0.5f
            val topPadding = size.height * 0.1f
            val plotHeight = size.height * 0.8f

            drawLine(
                color = theme.borderSubtle,
                start = Offset(0f, topPadding + plotHeight),
                end = Offset(size.width, topPadding + plotHeight),
                strokeWidth = 1.dp.toPx(),
            )

            usage.forEachIndexed { index, day ->
                val barHeight = (day.usageYuan / maxUsage).toFloat() * plotHeight
                val left = index * barAreaWidth + (barAreaWidth - barWidth) / 2
                val top = topPadding + plotHeight - barHeight
                drawRect(
                    color = if (day.hasRecharge) theme.borderSubtle else accent,
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(barWidth, barHeight.coerceAtLeast(1f)),
                )
            }
        }
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        ) {
            Text(TimeUtils.formatDateOnly(usage.first().dayStartMillis), style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
            Text(TimeUtils.formatDateOnly(usage.last().dayStartMillis), style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
        }
        if (usage.any { it.hasRecharge }) {
            Text(
                "灰色柱子表示当天期间发生过充值，无法从净余额变化反推真实用电量",
                style = SchoolHelpType.headerLabelEn,
                color = theme.textSecondary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun EmptyChartHint(modifier: Modifier = Modifier) {
    val theme = LocalSchoolHelpTheme.current
    Box(modifier = modifier.fillMaxWidth().height(CHART_HEIGHT), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Text("数据还不够，多查询几次或等后台同步攒一些历史数据再来看", color = theme.textSecondary)
    }
}
