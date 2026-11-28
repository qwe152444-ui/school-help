package com.schoolhelp.app.feature.schedule.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import kotlinx.coroutines.launch

private val WEEKDAY_CN = listOf("一", "二", "三", "四", "五", "六", "日")

/**
 * 课程表页面——默认展示周视图网格（参考拾光课程表的核心体验：按周切换、网格排布），
 * 顶部按钮可以切到"全局课程管理"列表做增删，也可以从系统文件选择器导入 JSON/ICS 课表。
 * 删除课程一律先弹确认框，避免误触（点课程块/记录行）直接丢数据。
 */
@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var showManageList by remember { mutableStateOf(false) }
    var showAddCourse by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CourseEntity?>(null) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val now = remember { System.currentTimeMillis() }
    val displayedWeek = state.displayedWeek(now)

    val launchFilePicker = rememberScheduleFilePicker(
        onJsonPicked = { content ->
            viewModel.importJson(content) { result ->
                importMessage = result.fold(
                    onSuccess = { summary ->
                        "导入成功，新增 ${summary.courseCount} 门课程" +
                            if (summary.semesterStartAutoSet) "，并自动识别写入了学期开始日期" else ""
                    },
                    onFailure = { e -> "导入失败：${e.message ?: "JSON 格式不对"}" },
                )
            }
        },
        onIcsPicked = { content ->
            viewModel.importIcs(content) { result ->
                importMessage = result.fold(
                    onSuccess = { count -> "导入成功，新增 $count 门课程" },
                    onFailure = { e -> "导入失败：${e.message ?: "ICS 文件解析失败"}" },
                )
            }
        },
        onError = { message -> importMessage = message },
    )

    val launchExportPicker = rememberScheduleExportLauncher(
        onLocationPicked = { uri: Uri ->
            coroutineScope.launch {
                try {
                    val json = viewModel.exportAllAsJson()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    }
                    importMessage = "已导出备份文件"
                } catch (e: Exception) {
                    importMessage = "导出失败：${e.message}"
                }
            }
        },
    )

    pendingDelete?.let { course ->
        ConfirmDeleteCourseDialog(
            course = course,
            onConfirm = {
                viewModel.deleteCourse(course)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null },
        )
    }

    importMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { importMessage = null },
            title = { Text("导入课表") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { importMessage = null }) { Text("知道了") } },
        )
    }

    if (showAddCourse) {
        AddEditCourseScreen(
            onSubmit = { name, teacher, location, dayOfWeek, startPeriod, endPeriod, weeks ->
                if (name.isNotBlank()) {
                    viewModel.addCourse(name, teacher, location, dayOfWeek, startPeriod, endPeriod, weeks, "#161616")
                    showAddCourse = false
                }
            },
            onCancel = { showAddCourse = false },
            modifier = modifier,
        )
        return
    }

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(enLabel = "SCHEDULE", cnTitle = "课程表")
            Row {
                SchoolHelpButton(text = "+ 新增", onClick = { showAddCourse = true }, primary = false)
                SchoolHelpButton(
                    text = "导入",
                    onClick = launchFilePicker,
                    primary = false,
                    modifier = Modifier.padding(start = 8.dp),
                )
                SchoolHelpButton(
                    text = "导出",
                    onClick = launchExportPicker,
                    primary = false,
                    modifier = Modifier.padding(start = 8.dp),
                )
                SchoolHelpButton(
                    text = if (showManageList) "周表" else "管理",
                    onClick = { showManageList = !showManageList },
                    primary = false,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }

        if (state.courses.isEmpty()) {
            EmptyScheduleHint(onImportClick = launchFilePicker, modifier = Modifier.padding(top = 32.dp))
            return@Column
        }

        if (showManageList) {
            LazyColumn(modifier = Modifier.padding(top = 16.dp)) {
                items(state.courses, key = { it.id }) { course ->
                    RecordRow(
                        index = "${WEEKDAY_CN[(course.dayOfWeek - 1).coerceIn(0, 6)]} · ${course.startPeriod}-${course.endPeriod}节",
                        date = course.location.ifBlank { "地点未填写" },
                        name = course.name,
                        value = course.teacher.ifBlank { "—" },
                        onClick = { pendingDelete = course },
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SchoolHelpButton(text = "上一周", onClick = viewModel::goToPreviousWeek, primary = false)
                Text("第 $displayedWeek 周" + if (state.weekOffset == 0) "（本周）" else "")
                Row {
                    if (state.weekOffset != 0) {
                        SchoolHelpButton(text = "回到本周", onClick = viewModel::resetToCurrentWeek, primary = false, modifier = Modifier.padding(end = 8.dp))
                    }
                    SchoolHelpButton(text = "下一周", onClick = viewModel::goToNextWeek, primary = false)
                }
            }
            if (state.semesterStartMillis == null) {
                Text("还没设置学期开始日期，周次按第 1 周显示 —— 去设置里配置一下。")
            }

            WeekScheduleGrid(
                courses = state.courses,
                weekNumber = displayedWeek,
                modifier = Modifier.padding(top = 8.dp),
                onCourseClick = { pendingDelete = it },
            )
        }
    }
}

@Composable
private fun ConfirmDeleteCourseDialog(
    course: CourseEntity,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("删除课程") },
        text = { Text("确定要删除「${course.name}」吗？此操作不能撤销。") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("删除", color = androidx.compose.ui.graphics.Color(0xFFB3261E))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
private fun EmptyScheduleHint(onImportClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text("暂无课程")
        Text(
            "点击右上角「+ 新增」手动添加，或「导入」选择 JSON / ICS 课表文件",
            modifier = Modifier.padding(top = 8.dp),
        )
        SchoolHelpButton(text = "导入课表文件", onClick = onImportClick, primary = false, modifier = Modifier.padding(top = 12.dp))
    }
}
