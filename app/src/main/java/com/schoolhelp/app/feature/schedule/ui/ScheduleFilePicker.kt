package com.schoolhelp.app.feature.schedule.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * 系统文件选择器（SAF，Storage Access Framework）——不需要申请存储权限，
 * 用户自己在系统选择器里挑文件即可。按文件内容判断是 ICS 还是 JSON，
 * 而不是只看扩展名（有些手机分享出来的文件扩展名不一定准）。
 */
@Composable
fun rememberScheduleFilePicker(
    onJsonPicked: (String) -> Unit,
    onIcsPicked: (String) -> Unit,
    onError: (String) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
            }
            if (content.isNullOrBlank()) {
                onError("文件是空的或读取失败")
                return@rememberLauncherForActivityResult
            }
            if (content.trimStart().startsWith("BEGIN:VCALENDAR")) {
                onIcsPicked(content)
            } else {
                onJsonPicked(content)
            }
        } catch (e: Exception) {
            onError("读取文件失败：${e.message}")
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

/**
 * 导出备份文件——用系统"创建文档"选择器让用户自己选保存位置，
 * 和导入对称，都走 SAF，不需要申请存储权限、也不碰应用私有目录之外的路径。
 * [ScheduleRepository.exportAllAsJson] 之前写好了却没有任何入口能触发，这里补上。
 */
@Composable
fun rememberScheduleExportLauncher(
    onLocationPicked: (Uri) -> Unit,
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) onLocationPicked(uri)
    }
    return {
        val timestamp = System.currentTimeMillis()
        launcher.launch("schoolhelp_schedule_backup_$timestamp.json")
    }
}
