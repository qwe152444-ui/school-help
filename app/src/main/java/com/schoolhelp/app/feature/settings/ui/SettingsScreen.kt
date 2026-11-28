package com.schoolhelp.app.feature.settings.ui

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme
import com.schoolhelp.app.core.designsystem.SchoolHelpThemeDefinition
import com.schoolhelp.app.core.designsystem.SchoolHelpThemeOverride
import com.schoolhelp.app.core.designsystem.SchoolHelpType
import com.schoolhelp.app.core.designsystem.ThemeRegistry
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).apply {
    timeZone = TimeZone.getDefault()
}

/**
 * 设置页——账号体系已移除，这里是唯一的可配置项入口。
 * 内容整体用 verticalScroll 包裹：之前没有滚动时，页面内容比屏幕高，
 * 导致房间号、低余额阈值等排在后面的字段落在屏幕外摸不到
 * （表现为"只能看到楼栋，配置不到房间号"）。
 *
 * 保存电费设置这里加了显式的成功/失败反馈弹窗——之前点了保存按钮没有任何提示，
 * 用户没法确认到底存上了没有；同时 [ElectricityConfigRepository.setDormConfig]
 * 已经改成原子写入三个字段，不会再出现"楼栋已存、房间号还是旧值"的中间态。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val dormConfig by viewModel.dormConfig.collectAsState()
    val threshold by viewModel.lowBalanceThreshold.collectAsState()
    val darkModeConfig by viewModel.darkModeConfig.collectAsState()
    val themeId by viewModel.themeId.collectAsState()
    val semesterStartMillis by viewModel.semesterStartMillis.collectAsState()

    var buildingId by remember(dormConfig) { mutableStateOf(dormConfig.buildingId) }
    var buildingName by remember(dormConfig) { mutableStateOf(dormConfig.buildingName) }
    var roomId by remember(dormConfig) { mutableStateOf(dormConfig.roomId) }
    var thresholdText by remember(threshold) { mutableStateOf(threshold.toString()) }
    var semesterStartText by remember(semesterStartMillis) {
        mutableStateOf(semesterStartMillis?.let { DATE_FORMAT.format(it) } ?: "")
    }
    var semesterError by remember { mutableStateOf<String?>(null) }
    var buildingDropdownExpanded by remember { mutableStateOf(false) }
    var dormSaveMessage by remember { mutableStateOf<String?>(null) }

    dormSaveMessage?.let { message ->
        AlertDialog(
            onDismissRequest = { dormSaveMessage = null },
            title = { Text("电费设置") },
            text = { Text(message) },
            confirmButton = { TextButton(onClick = { dormSaveMessage = null }) { Text("知道了") } },
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        SectionHeader(enLabel = "SETTINGS", cnTitle = "设置")

        Text("外观", modifier = Modifier.padding(top = 20.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("深浅模式", modifier = Modifier.padding(end = 12.dp))
        }
        Row(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
            DarkModeOption("跟随系统", DarkModeConfig.FOLLOW_SYSTEM, darkModeConfig, viewModel::setDarkModeConfig)
            DarkModeOption("浅色", DarkModeConfig.LIGHT, darkModeConfig, viewModel::setDarkModeConfig, Modifier.padding(start = 8.dp))
            DarkModeOption("深色", DarkModeConfig.DARK, darkModeConfig, viewModel::setDarkModeConfig, Modifier.padding(start = 8.dp))
        }

        val previewIsDark = when (darkModeConfig) {
            DarkModeConfig.FOLLOW_SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            DarkModeConfig.LIGHT -> false
            DarkModeConfig.DARK -> true
        }

        Text("主题", modifier = Modifier.padding(top = 16.dp))
        ThemeSelectorRow(
            selectedThemeId = themeId,
            darkMode = previewIsDark,
            onSelect = viewModel::setThemeId,
            modifier = Modifier.padding(top = 8.dp),
        )

        Text("课程表 · 学期设置", modifier = Modifier.padding(top = 24.dp))
        OutlinedTextField(
            semesterStartText,
            { semesterStartText = it },
            label = { Text("学期第一周的周一日期（yyyy-MM-dd）") },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        semesterError?.let { Text(it, modifier = Modifier.padding(top = 4.dp)) }
        SchoolHelpButton(
            text = "保存学期设置",
            primary = false,
            onClick = {
                try {
                    val millis = DATE_FORMAT.parse(semesterStartText)?.time
                    if (millis == null) {
                        semesterError = "日期格式不对，请用 yyyy-MM-dd"
                    } else {
                        viewModel.setSemesterStart(millis)
                        semesterError = null
                    }
                } catch (e: Exception) {
                    semesterError = "日期格式不对，请用 yyyy-MM-dd"
                }
            },
            modifier = Modifier.padding(top = 8.dp),
        )

        Text("电费查询 · 宿舍配置", modifier = Modifier.padding(top = 24.dp))

        ExposedDropdownMenuBox(
            expanded = buildingDropdownExpanded,
            onExpandedChange = { buildingDropdownExpanded = it },
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) {
            OutlinedTextField(
                value = buildingName.ifBlank { "点击从列表选择楼栋（或下方手填 ID）" },
                onValueChange = {},
                readOnly = true,
                label = { Text("楼栋（从已知列表选择）") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = buildingDropdownExpanded) },
                // 当前项目锁定的 Compose BOM(2024.09.03) 对应的 Material3 版本只有无参版本，
                // 带类型参数的新 API 在这个版本里不存在——无参版本会有过时警告但能正常编译运行。
                modifier = Modifier.fillMaxWidth().menuAnchor(),
            )
            ExposedDropdownMenu(
                expanded = buildingDropdownExpanded,
                onDismissRequest = { buildingDropdownExpanded = false },
            ) {
                viewModel.knownBuildings.forEach { building ->
                    DropdownMenuItem(
                        text = { Text("${building.name}（ID: ${building.id}）") },
                        onClick = {
                            buildingId = building.id
                            buildingName = building.name
                            buildingDropdownExpanded = false
                        },
                    )
                }
            }
        }

        Text(
            "没在列表里？在下面手动填楼栋 ID 和名称（需要向后勤或自行抓包确认，不要瞎猜）。",
            modifier = Modifier.padding(top = 8.dp),
        )
        OutlinedTextField(buildingId, { buildingId = it }, label = { Text("楼栋 ID") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(buildingName, { buildingName = it }, label = { Text("楼栋名称") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(roomId, { roomId = it }, label = { Text("房间号") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(thresholdText, { thresholdText = it }, label = { Text("低余额提醒阈值（元）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))

        SchoolHelpButton(
            text = "保存电费设置",
            onClick = {
                val trimmedBuildingId = buildingId.trim()
                val trimmedBuildingName = buildingName.trim()
                val trimmedRoomId = roomId.trim()

                when {
                    trimmedBuildingId.isBlank() -> dormSaveMessage = "楼栋 ID 不能为空，先从列表选一个或手动填写"
                    trimmedRoomId.isBlank() -> dormSaveMessage = "房间号不能为空，电费页需要房间号才能查询"
                    else -> {
                        viewModel.setDormConfig(trimmedBuildingId, trimmedBuildingName, trimmedRoomId)
                        thresholdText.toDoubleOrNull()?.let { viewModel.setLowBalanceThreshold(it) }
                        dormSaveMessage = "已保存：$trimmedBuildingName（ID: $trimmedBuildingId） $trimmedRoomId 房\n" +
                            "现在可以去电费页查询了"
                    }
                }
            },
            modifier = Modifier.padding(top = 16.dp),
        )

        Text(
            "校园卡余额查询暂未接入真实接口，等接口信息确认后再开放。",
            modifier = Modifier.padding(top = 24.dp, bottom = 32.dp),
        )
    }
}

/** 三选一的深浅模式单选按钮——复用 SchoolHelpButton 的"选中=强调色底"视觉语言。 */
@Composable
private fun DarkModeOption(
    label: String,
    value: DarkModeConfig,
    current: DarkModeConfig,
    onSelect: (DarkModeConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    SchoolHelpButton(
        text = label,
        onClick = { onSelect(value) },
        primary = current == value,
        modifier = modifier,
    )
}

/**
 * 主题选择行——每张卡片用 [SchoolHelpThemeOverride] 局部包裹，渲染"切到这套主题会是什么样"
 * 的真实预览（纸色背景 + 强调色色块 + 示例文字），不会影响、不会读取应用当前实际生效的主题。
 * 跟随当前的深浅模式开关一起预览，这样用户看到的和实际切换后看到的效果一致。
 */
@Composable
private fun ThemeSelectorRow(
    selectedThemeId: String,
    darkMode: Boolean,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(modifier = modifier.fillMaxWidth()) {
        items(ThemeRegistry.all()) { definition ->
            ThemePreviewCard(
                definition = definition,
                darkMode = darkMode,
                selected = definition.id == selectedThemeId,
                onClick = { onSelect(definition.id) },
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

@Composable
private fun ThemePreviewCard(
    definition: SchoolHelpThemeDefinition,
    darkMode: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SchoolHelpThemeOverride(theme = definition, darkTheme = darkMode) {
        val previewTheme = LocalSchoolHelpTheme.current
        Column(
            modifier = modifier
                .width(120.dp)
                .clickable(onClick = onClick)
                .background(previewTheme.backgroundPaper)
                .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) previewTheme.accentPrimary else previewTheme.borderSubtle))
                .padding(12.dp),
        ) {
            Box(Modifier.size(24.dp).background(previewTheme.accentPrimary))
            Text(definition.displayNameCn, style = SchoolHelpType.bodyCn, color = previewTheme.textPrimary, modifier = Modifier.padding(top = 8.dp))
            Text(definition.displayNameEn, style = SchoolHelpType.headerLabelEn, color = previewTheme.textSecondary)
        }
    }
}
