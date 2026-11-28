package com.schoolhelp.app.feature.focus.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.common.TimeUtils
import com.schoolhelp.app.core.designsystem.BigNumberDisplay
import com.schoolhelp.app.core.designsystem.EndfieldPanel
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader

/** 专注时长档位——常见的番茄钟/深度工作时长，不止 25 分钟一种选择。 */
// 1 分钟档位是测试用的，方便快速验证计时器完整走完一轮流程，不用干等 15 分钟。
private val DURATION_PRESETS = listOf(1, 15, 25, 45, 60)

/** 专注学习页——倒计时看板统一用 EndfieldPanel 包裹，不裸放在背景上。 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(viewModel: FocusViewModel, modifier: Modifier = Modifier) {
    val timer by viewModel.timerState.collectAsState()
    val stats by viewModel.statsState.collectAsState()
    val recentSessions by viewModel.recentSessions.collectAsState()
    val minutes = timer.remainingSeconds / 60
    val seconds = timer.remainingSeconds % 60
    var selectedMinutes by remember { mutableIntStateOf(25) }

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        SectionHeader(enLabel = "FOCUS MODE", cnTitle = "专注学习")

        EndfieldPanel(moduleCode = "FOC // 03", modifier = Modifier.fillMaxWidth().padding(top = 24.dp)) {
            BigNumberDisplay(
                label = "REMAINING",
                value = "%02d:%02d".format(minutes, seconds),
                unit = "",
            )

            if (!timer.isRunning) {
                Text("选择时长", modifier = Modifier.padding(top = 24.dp))
                // 用 FlowRow 自动换行而不是固定 Row——5个时长档位（1/15/25/45/60分钟）在窄屏上
                // 硬塞一行会把"45分钟"这种较长文案挤成竖排，FlowRow 会自动换到第二行。
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DURATION_PRESETS.forEach { minutesOption ->
                        SchoolHelpButton(
                            text = "$minutesOption 分钟",
                            primary = selectedMinutes == minutesOption,
                            onClick = { selectedMinutes = minutesOption },
                        )
                    }
                }
            }

            Row(modifier = Modifier.padding(top = 24.dp)) {
                if (timer.isRunning) {
                    SchoolHelpButton(text = "放弃", onClick = viewModel::cancel, primary = false)
                } else {
                    SchoolHelpButton(text = "开始 $selectedMinutes 分钟专注", onClick = { viewModel.start(selectedMinutes) })
                }
            }
        }

        Row(modifier = Modifier.padding(top = 24.dp)) {
            BigNumberDisplay(label = "TODAY", value = "${stats.todayMinutes}", unit = "分钟")
            BigNumberDisplay(label = "THIS WEEK", value = "${stats.weekMinutes}", unit = "分钟", modifier = Modifier.padding(start = 32.dp))
        }
        Text("统计只计入已完成（未中途放弃）的专注时段", modifier = Modifier.padding(top = 8.dp))

        Text("最近记录", modifier = Modifier.padding(top = 24.dp))
        if (recentSessions.isEmpty()) {
            Text("还没有专注记录", modifier = Modifier.padding(top = 8.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
                items(recentSessions, key = { it.id }) { session ->
                    RecordRow(
                        index = TimeUtils.formatDateOnly(session.startedAtMillis),
                        date = TimeUtils.formatForDisplay(session.startedAtMillis),
                        name = if (session.completed) "已完成" else "已放弃",
                        value = "${session.durationMinutes} 分钟",
                    )
                }
            }
        }
    }
}
