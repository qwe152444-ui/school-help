package com.schoolhelp.app.feature.schedule.ui

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.RecordRow
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupEntity
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val WEEKDAY_CN = listOf("一", "二", "三", "四", "五", "六", "日")

private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
    timeZone = TimeZone.getDefault()
}

/**
 * 课程表页面——默认展示周视图网格（参考拾光课程表的核心体验：按周切换、网格排布），
 * 顶部按钮可以切到"全局课程管理"列表做增删，也可以从系统文件选择器导入 JSON/ICS 课表。
 * 删除课程一律先弹确认框，避免误触（点课程块/记录行）直接丢数据。
 *
 * 多套课表分组上线后，顶部多了一行课表切换标签，每套课表的学期开始日期各自独立配置，
 * 不再是全局设置；学期日期的设置入口挪进了"管理课表"弹窗，用系统日期选择器而不是
 * 手动输入文本，释放了首屏的垂直展示空间。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ScheduleScreen(viewModel: ScheduleViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    var showManageList by remember { mutableStateOf(false) }
    var showAddCourse by remember { mutableStateOf(false) }
    var showGroupManager by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<CourseEntity?>(null) }
    var importMessage by remember { mutableStateOf<String?>(null) }
    var showWeekJumpPanel by remember { mutableStateOf(false) }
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
                    val json = viewModel.exportActiveGroupAsJson()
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

    if (showGroupManager) {
        GroupManagerDialog(
            groups = state.groups,
            activeGroupId = state.activeGroupId,
            canDelete = state.canDeleteActiveGroup,
            onCreate = { name -> viewModel.createGroup(name) },
            onRename = { id, name -> viewModel.renameGroup(id, name) },
            onDelete = { id ->
                viewModel.deleteGroup(id) { success ->
                    if (!success) importMessage = "至少要保留一套课表，不能删到一个不剩"
                }
            },
            onSetSemesterStart = { id, millis -> viewModel.setSemesterStart(id, millis) },
            onDismiss = { showGroupManager = false },
        )
    }

    if (showAddCourse) {
        // "+ 新增"是局部操作，不应该瞬间硬切整个页面——改成从底部滑出的切角抽屉，
        // 背后的课程表页面始终可见（半透明遮罩），不会让用户觉得"跳转"丢失了上下文。
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { showAddCourse = false },
            sheetState = sheetState,
        ) {
            AddEditCourseScreen(
                onSubmit = { name, teacher, location, dayOfWeek, startPeriod, endPeriod, weeks ->
                    if (name.isNotBlank()) {
                        viewModel.addCourse(name, teacher, location, dayOfWeek, startPeriod, endPeriod, weeks, "#161616")
                        showAddCourse = false
                    }
                },
                onCancel = { showAddCourse = false },
            )
        }
    }

    Column(modifier = modifier.fillMaxSize().padding(20.dp)) {
        // 标题独占第一行，操作按钮组放第二行——之前标题和4个按钮挤在同一行，
        // 窄屏上最右侧的按钮会被压成竖排文字，这是P0级的布局崩溃问题。
        SectionHeader(enLabel = "SCHEDULE", cnTitle = "课程表")
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SchoolHelpButton(text = "+ 新增", onClick = { showAddCourse = true }, primary = false, modifier = Modifier.weight(1f))
            SchoolHelpButton(text = "导入", onClick = launchFilePicker, primary = false, modifier = Modifier.weight(1f))
            SchoolHelpButton(text = "导出", onClick = launchExportPicker, primary = false, modifier = Modifier.weight(1f))
            SchoolHelpButton(
                text = if (showManageList) "周表" else "管理",
                onClick = { showManageList = !showManageList },
                primary = false,
                modifier = Modifier.weight(1f),
            )
        }

        GroupTabRow(
            groups = state.groups,
            activeGroupId = state.activeGroupId,
            onSelect = viewModel::switchGroup,
            onManage = { showGroupManager = true },
            modifier = Modifier.padding(top = 12.dp),
        )

        if (state.courses.isEmpty() && state.activeGroup != null) {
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
            if (showWeekJumpPanel) {
                WeekJumpPanel(
                    currentWeek = displayedWeek,
                    onJump = { target ->
                        viewModel.jumpToWeek(target, now)
                        showWeekJumpPanel = false
                    },
                    onDismiss = { showWeekJumpPanel = false },
                )
            }

            if (state.activeGroup?.semesterStartMillis == null) {
                Text(
                    "还没设置学期开始日期，周次按第 1 周显示——去「管理课表」里设置。",
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            WeekPagerSection(
                courses = state.courses,
                weekOffset = state.weekOffset,
                realCurrentWeek = state.realCurrentWeek(now),
                displayedWeek = displayedWeek,
                onWeekOffsetChanged = viewModel::setWeekOffset,
                onPreviousWeek = viewModel::goToPreviousWeek,
                onNextWeek = viewModel::goToNextWeek,
                onResetToCurrentWeek = viewModel::resetToCurrentWeek,
                onWeekLabelClick = { showWeekJumpPanel = true },
                modifier = Modifier.padding(top = 8.dp),
                onCourseClick = { pendingDelete = it },
            )
        }
    }
}

/** 课表分组切换标签——横向滑动，选中态复用 SchoolHelpButton 的"选中=强调色底"视觉语言。 */
@Composable
private fun GroupTabRow(
    groups: List<ScheduleGroupEntity>,
    activeGroupId: Long,
    onSelect: (Long) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier = modifier.fillMaxWidth()) {
        items(groups, key = { it.id }) { group ->
            SchoolHelpButton(
                text = group.name,
                onClick = { onSelect(group.id) },
                primary = group.id == activeGroupId,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
        item {
            SchoolHelpButton(text = "管理课表", onClick = onManage, primary = false)
        }
    }
}

private const val PAGER_HALF_RANGE = 260
private const val PAGER_CENTER = PAGER_HALF_RANGE

/**
 * 周次切换升级——用 HorizontalPager 支持左右丝滑滑动切换周次，替代之前"上一周/下一周"
 * 按钮的紧凑点击交互；点击中间的周次标签弹出快速跳转面板。
 *
 * 分页范围是相对真实当前周 ±260 周（约 ±5 年）的一个固定窗口，不是真正无限——
 * 这是 HorizontalPager 需要一个有限 pageCount 的现实限制，对日常使用来说足够宽裕。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeekPagerSection(
    courses: List<CourseEntity>,
    weekOffset: Int,
    realCurrentWeek: Int,
    displayedWeek: Int,
    onWeekOffsetChanged: (Int) -> Unit,
    onPreviousWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onResetToCurrentWeek: () -> Unit,
    onWeekLabelClick: () -> Unit,
    onCourseClick: (CourseEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(
        initialPage = (PAGER_CENTER + weekOffset).coerceIn(0, PAGER_HALF_RANGE * 2),
        pageCount = { PAGER_HALF_RANGE * 2 + 1 },
    )

    // 外部（按钮/跳转面板）改变 weekOffset 时，把 Pager 滚动过去。
    LaunchedEffect(weekOffset) {
        val targetPage = (PAGER_CENTER + weekOffset).coerceIn(0, PAGER_HALF_RANGE * 2)
        if (pagerState.currentPage != targetPage) {
            pagerState.animateScrollToPage(targetPage)
        }
    }
    // 用户手指滑动 Pager 后，把结果同步回 weekOffset；两个 LaunchedEffect 互相只在值
    // 真正不一致时才触发对方，不会出现滚动和状态更新互相抢的死循环。
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { page ->
            val offset = page - PAGER_CENTER
            if (offset != weekOffset) {
                onWeekOffsetChanged(offset)
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SchoolHelpButton(text = "上一周", onClick = onPreviousWeek, primary = false)
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.clickable { onWeekLabelClick() },
            ) {
                Text("第 $displayedWeek 周" + if (weekOffset == 0) "（本周）" else "")
            }
            Row {
                if (weekOffset != 0) {
                    SchoolHelpButton(text = "回到本周", onClick = onResetToCurrentWeek, primary = false, modifier = Modifier.padding(end = 8.dp))
                }
                SchoolHelpButton(text = "下一周", onClick = onNextWeek, primary = false)
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val pageWeek = (realCurrentWeek + (page - PAGER_CENTER)).coerceAtLeast(1)
            WeekScheduleGrid(
                courses = courses,
                weekNumber = pageWeek,
                onCourseClick = onCourseClick,
            )
        }
    }
}

/** 周次快速跳转面板——点击"第13周"这个标签弹出，直接输入目标周数跳转，不用一周一周点。 */
@Composable
private fun WeekJumpPanel(
    currentWeek: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var weekText by remember { mutableStateOf(currentWeek.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("跳转到第几周") },
        text = {
            OutlinedTextField(
                value = weekText,
                onValueChange = { weekText = it },
                label = { Text("周数") },
            )
        },
        confirmButton = {
            TextButton(onClick = {
                weekText.toIntOrNull()?.takeIf { it >= 1 }?.let(onJump)
            }) { Text("跳转") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

/**
 * 管理课表分组——新建 / 重命名 / 删除（删除一律二次确认，且不能删到一个不剩），
 * 以及每套课表各自的学期开始日期（系统日期选择器，不再是手动输入文本）。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GroupManagerDialog(
    groups: List<ScheduleGroupEntity>,
    activeGroupId: Long,
    canDelete: Boolean,
    onCreate: (String) -> Unit,
    onRename: (Long, String) -> Unit,
    onDelete: (Long) -> Unit,
    onSetSemesterStart: (Long, Long) -> Unit,
    onDismiss: () -> Unit,
) {
    var newGroupName by remember { mutableStateOf("") }
    var renamingGroup by remember { mutableStateOf<ScheduleGroupEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingDeleteGroup by remember { mutableStateOf<ScheduleGroupEntity?>(null) }
    var pickingDateForGroup by remember { mutableStateOf<ScheduleGroupEntity?>(null) }
    val sheetState = rememberModalBottomSheetState()

    pickingDateForGroup?.let { group ->
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = group.semesterStartMillis)
        DatePickerDialog(
            onDismissRequest = { pickingDateForGroup = null },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { onSetSemesterStart(group.id, it) }
                    pickingDateForGroup = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { pickingDateForGroup = null }) { Text("取消") } },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingDeleteGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { pendingDeleteGroup = null },
            title = { Text("删除课表") },
            text = { Text("确定要删除「${group.name}」吗？这套课表下的全部课程都会一起删除，此操作不能撤销。") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(group.id)
                    pendingDeleteGroup = null
                }) {
                    Text("删除", color = androidx.compose.ui.graphics.Color(0xFFB3261E))
                }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteGroup = null }) { Text("取消") } },
        )
    }

    renamingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = { renamingGroup = null },
            title = { Text("重命名课表") },
            text = {
                OutlinedTextField(value = renameText, onValueChange = { renameText = it }, label = { Text("课表名称") })
            },
            confirmButton = {
                TextButton(onClick = {
                    onRename(group.id, renameText)
                    renamingGroup = null
                }) { Text("保存") }
            },
            dismissButton = { TextButton(onClick = { renamingGroup = null }) { Text("取消") } },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // 眉标展示完整来源路径，标题复用触发按钮文案"管理课表"。
            SectionHeader(enLabel = "SCHEDULE > MANAGE", cnTitle = "管理课表")
            Column(modifier = Modifier.padding(top = 16.dp)) {
                groups.forEach { group ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(group.name + if (group.id == activeGroupId) "（当前）" else "")
                            Row {
                                TextButton(onClick = {
                                    renameText = group.name
                                    renamingGroup = group
                                }) { Text("重命名") }
                                TextButton(
                                    enabled = canDelete,
                                    onClick = { pendingDeleteGroup = group },
                                ) {
                                    Text(
                                        "删除",
                                        color = if (canDelete) androidx.compose.ui.graphics.Color(0xFFB3261E) else androidx.compose.ui.graphics.Color.Gray,
                                    )
                                }
                            }
                        }
                        TextButton(onClick = { pickingDateForGroup = group }) {
                            Text(
                                "学期开始日期：" + (group.semesterStartMillis?.let { DATE_FORMAT.format(it) } ?: "未设置"),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newGroupName,
                    onValueChange = { newGroupName = it },
                    label = { Text("新课表名称（留空自动命名）") },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
                SchoolHelpButton(
                    text = "+ 新建课表",
                    primary = false,
                    onClick = {
                        onCreate(newGroupName)
                        newGroupName = ""
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
                SchoolHelpButton(
                    text = "完成",
                    primary = false,
                    onClick = onDismiss,
                    modifier = Modifier.padding(top = 16.dp, bottom = 16.dp),
                )
            }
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
