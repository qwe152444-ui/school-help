package com.schoolhelp.app.feature.electricity.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.common.TimeUtils
import com.schoolhelp.app.core.designsystem.BigNumberDisplay
import com.schoolhelp.app.core.designsystem.EndfieldPanel
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.RecordStatus
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SchoolHelpType
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.core.designsystem.StatusMark

/** 电费页——余额看板和图表统一用 EndfieldPanel 包裹，不裸放在背景上。 */
@Composable
fun ElectricityScreen(viewModel: ElectricityViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        SectionHeader(enLabel = "ELECTRICITY", cnTitle = "宿舍电费")

        if (!state.dormConfig.isConfigured) {
            Text("还没有配置宿舍楼栋和房间号，去设置里填一下吧。", modifier = Modifier.padding(top = 20.dp))
        } else {
            EndfieldPanel(moduleCode = "PWR // 01", modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
                BigNumberDisplay(
                    label = "${state.dormConfig.buildingName} · ${state.dormConfig.roomId}房",
                    value = state.latest?.balanceYuan?.let { "%.2f".format(it) } ?: "--",
                    unit = "元",
                )

                TelemetryMetricsRow(
                    avgDailyUsageYuan = state.avgDailyUsageYuan,
                    estimatedDaysRemaining = state.estimatedDaysRemaining,
                    modifier = Modifier.padding(top = 12.dp),
                )

                if (state.isLowBalance && state.latest?.balanceYuan != null) {
                    StatusMark(label = "LOW BALANCE · 余额偏低", status = RecordStatus.ATTENTION, modifier = Modifier.padding(top = 8.dp))
                }

                state.latest?.let {
                    Text(
                        "上次查询：${TimeUtils.formatForDisplay(it.fetchedAtMillis)}" +
                            if (!it.isSuccess) "（上次查询失败：${it.rawMessage}）" else "",
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                state.lastMessage?.let {
                    Text(it, modifier = Modifier.padding(top = 8.dp))
                }

                SchoolHelpButton(
                    text = if (state.isRefreshing) "查询中…" else "立即查询",
                    onClick = { viewModel.refresh(force = true) },
                    modifier = Modifier.padding(top = 16.dp),
                )
            }

            EndfieldPanel(moduleCode = "PWR // 02", modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text("用电趋势")
                // 图表维度切换和时间范围切换拆成上下两行——之前挤在同一行，窄屏上"30天"
                // 这种两个字的按钮会被压成竖排三行，这是P0级的布局崩溃问题。
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SchoolHelpButton(
                        text = "趋势折线",
                        onClick = { viewModel.setChartKind(ChartKind.TREND_LINE) },
                        primary = state.selectedChartKind == ChartKind.TREND_LINE,
                        modifier = Modifier.weight(1f),
                    )
                    SchoolHelpButton(
                        text = "每日用电",
                        onClick = { viewModel.setChartKind(ChartKind.DAILY_USAGE_BAR) },
                        primary = state.selectedChartKind == ChartKind.DAILY_USAGE_BAR,
                        modifier = Modifier.weight(1f),
                    )
                    SchoolHelpButton(
                        text = "耗电网格",
                        onClick = { viewModel.setChartKind(ChartKind.HEAT_GRID) },
                        primary = state.selectedChartKind == ChartKind.HEAT_GRID,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChartRangeDays.entries.forEach { range ->
                        SchoolHelpButton(
                            text = range.label,
                            onClick = { viewModel.setChartRange(range) },
                            primary = state.chartRange == range,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                when (state.selectedChartKind) {
                    ChartKind.TREND_LINE -> BalanceTrendChart(
                        points = state.trendPoints,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    ChartKind.DAILY_USAGE_BAR -> DailyUsageChart(
                        usage = state.dailyUsage,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                    ChartKind.HEAT_GRID -> EnergyHeatGrid(
                        usage = state.dailyUsage,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }

            Text("历史快照（本机记录，不是学校账单明细）", modifier = Modifier.padding(top = 24.dp))
            LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                items(state.history, key = { it.id }) { snapshot ->
                    RecordRow(
                        index = TimeUtils.formatDateOnly(snapshot.fetchedAtMillis),
                        date = TimeUtils.formatForDisplay(snapshot.fetchedAtMillis),
                        name = if (snapshot.isSuccess) "查询成功" else "查询失败",
                        value = snapshot.balanceYuan?.let { "%.2f 元".format(it) } ?: "—",
                    )
                }
            }
        }
    }
}

/**
 * 日均消耗 / 预计可用天数——两项强制等宽数字（fontFeatureSettings = "tnum"）的核心预估指标。
 * 历史快照不足 2 条无法计算时显示占位符并给出提示，不编造数字。
 */
@Composable
private fun TelemetryMetricsRow(
    avgDailyUsageYuan: Double?,
    estimatedDaysRemaining: Double?,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    val tabularStyle = SchoolHelpType.headingCn.copy(
        fontFeatureSettings = "tnum",
    )
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        Column {
            Text("AVG/DAY · 日均消耗", style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
            Text(
                avgDailyUsageYuan?.let { "%.2f 元".format(it) } ?: "-- 元",
                style = tabularStyle,
                color = theme.textPrimary,
            )
        }
        Column {
            Text("EST. DAYS · 预计可用天数", style = SchoolHelpType.headerLabelEn, color = theme.textSecondary)
            Text(
                estimatedDaysRemaining?.let { "%.0f 天".format(it) } ?: "-- 天",
                style = tabularStyle,
                color = theme.textPrimary,
            )
        }
    }
    if (avgDailyUsageYuan == null) {
        Text(
            "历史数据不足，多查询几次或等后台同步攒一些数据后再来看预估",
            style = SchoolHelpType.headerLabelEn,
            color = theme.textSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}
