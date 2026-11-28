package com.schoolhelp.app.feature.electricity.ui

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
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.common.TimeUtils
import com.schoolhelp.app.core.designsystem.BigNumberDisplay
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.RecordStatus
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.core.designsystem.StatusMark

@Composable
fun ElectricityScreen(viewModel: ElectricityViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        SectionHeader(enLabel = "ELECTRICITY", cnTitle = "宿舍电费")

        if (!state.dormConfig.isConfigured) {
            Text("还没有配置宿舍楼栋和房间号，去设置里填一下吧。", modifier = Modifier.padding(top = 20.dp))
        } else {
            BigNumberDisplay(
                label = "${state.dormConfig.buildingName} · ${state.dormConfig.roomId}房",
                value = state.latest?.balanceYuan?.let { "%.2f".format(it) } ?: "--",
                unit = "元",
                modifier = Modifier.padding(top = 20.dp),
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

            Text("用电趋势", modifier = Modifier.padding(top = 24.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                SchoolHelpButton(
                    text = "趋势折线",
                    onClick = { viewModel.setChartKind(ChartKind.TREND_LINE) },
                    primary = state.selectedChartKind == ChartKind.TREND_LINE,
                )
                SchoolHelpButton(
                    text = "每日用电",
                    onClick = { viewModel.setChartKind(ChartKind.DAILY_USAGE_BAR) },
                    primary = state.selectedChartKind == ChartKind.DAILY_USAGE_BAR,
                    modifier = Modifier.padding(start = 8.dp),
                )
                Row(modifier = Modifier.padding(start = 16.dp)) {
                    ChartRangeDays.entries.forEach { range ->
                        SchoolHelpButton(
                            text = range.label,
                            onClick = { viewModel.setChartRange(range) },
                            primary = state.chartRange == range,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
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
