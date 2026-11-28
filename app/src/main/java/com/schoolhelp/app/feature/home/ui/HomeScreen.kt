package com.schoolhelp.app.feature.home.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.BigNumberDisplay
import com.schoolhelp.app.core.designsystem.EndfieldPanel
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.core.designsystem.ThreeColorBar

/** 首页——电费余额、今日课程统一用 EndfieldPanel 包裹，不裸放在背景上。 */
@Composable
fun HomeScreen(viewModel: HomeViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        ThreeColorBar()
        SectionHeader(enLabel = "OVERVIEW", cnTitle = "今日概览", modifier = Modifier.padding(top = 12.dp))

        EndfieldPanel(moduleCode = "PWR // 01", modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            if (state.dormConfigured) {
                BigNumberDisplay(
                    label = "宿舍电费余额",
                    value = state.electricityBalance?.balanceYuan?.let { "%.2f".format(it) } ?: "--",
                    unit = "元",
                )
            } else {
                Text("还没有配置宿舍楼栋/房间号")
            }
        }

        EndfieldPanel(moduleCode = "SCH // 02", modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
            if (state.todayCourses.isEmpty()) {
                Text("今天没有课程安排")
            } else {
                state.todayCourses.forEach { course ->
                    RecordRow(
                        index = "${course.startPeriod}-${course.endPeriod}节",
                        date = course.location,
                        name = course.name,
                        value = course.teacher,
                    )
                }
            }
        }
    }
}
