package com.schoolhelp.app.feature.schedule.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader

/** 和 WeekScheduleGrid 的网格节次数保持一致——超出这个范围的课程在周视图里会显示不出来。 */
private const val MAX_PERIOD = 10

/**
 * 手动添加课程的表单——周次/节次用简单文本输入，先把流程打通，后续可以换成选择器。
 *
 * 之前这里完全没有输入校验：星期几填 13、结束节次填 0、开始节次晚于结束节次都能"保存成功"，
 * 只是在周视图里因为超出范围被悄悄过滤掉，用户完全不知道自己填错了。现在先校验、报错，
 * 而不是悄悄接受明显不合理的数据。
 */
@Composable
fun AddEditCourseScreen(
    onSubmit: (
        name: String,
        teacher: String,
        location: String,
        dayOfWeek: Int,
        startPeriod: Int,
        endPeriod: Int,
        weeks: String,
    ) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by remember { mutableStateOf("") }
    var teacher by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableStateOf("1") }
    var startPeriod by remember { mutableStateOf("1") }
    var endPeriod by remember { mutableStateOf("2") }
    var weeks by remember { mutableStateOf("1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(modifier = modifier.fillMaxWidth().padding(20.dp)) {
        // 眉标用完整来源路径（面包屑），标题复用触发按钮的文案"+ 新增"，
        // 确保触发按钮和弹出的界面100%对应，不会让用户迷失来源。
        SectionHeader(enLabel = "SCHEDULE > ADD COURSE", cnTitle = "+ 新增课程")
        Text("", modifier = Modifier.padding(top = 16.dp))

        OutlinedTextField(name, { name = it }, label = { Text("课程名称") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(teacher, { teacher = it }, label = { Text("教师（可选）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(location, { location = it }, label = { Text("上课地点") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(dayOfWeek, { dayOfWeek = it }, label = { Text("星期几（1-7，1=周一）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(startPeriod, { startPeriod = it }, label = { Text("开始节次（1-$MAX_PERIOD）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(endPeriod, { endPeriod = it }, label = { Text("结束节次（1-$MAX_PERIOD）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        OutlinedTextField(weeks, { weeks = it }, label = { Text("上课周次（逗号分隔）") }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))

        errorMessage?.let {
            Text(it, color = Color(0xFFB3261E), modifier = Modifier.padding(top = 8.dp))
        }

        Row(modifier = Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SchoolHelpButton(
                text = "保存",
                onClick = {
                    val dayValue = dayOfWeek.toIntOrNull()
                    val startValue = startPeriod.toIntOrNull()
                    val endValue = endPeriod.toIntOrNull()

                    val error = when {
                        name.isBlank() -> "课程名称不能为空"
                        dayValue == null || dayValue !in 1..7 -> "星期几必须是 1-7 之间的整数"
                        startValue == null || startValue !in 1..MAX_PERIOD -> "开始节次必须是 1-$MAX_PERIOD 之间的整数"
                        endValue == null || endValue !in 1..MAX_PERIOD -> "结束节次必须是 1-$MAX_PERIOD 之间的整数"
                        startValue > endValue -> "开始节次不能晚于结束节次"
                        else -> null
                    }

                    if (error != null) {
                        errorMessage = error
                    } else {
                        errorMessage = null
                        onSubmit(name, teacher, location, dayValue!!, startValue!!, endValue!!, weeks)
                    }
                },
            )
            SchoolHelpButton(text = "取消", onClick = onCancel, primary = false)
        }
    }
}
