package com.schoolhelp.app.feature.about.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.schoolhelp.app.core.designsystem.EndfieldPanel
import com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme
import com.schoolhelp.app.core.designsystem.SchoolHelpButton
import com.schoolhelp.app.core.designsystem.SectionHeader
import com.schoolhelp.app.core.update.ChangelogEntry

/**
 * 关于页——版本号 + 检查更新 + 变更日志 + 开源许可证入口。
 * 检查更新走 GitHub Release API（匿名调用，要求仓库公开，已确认项目仓库是公开的），
 * 只负责"查有没有新版本"，不做自动下载安装——新版本让用户自己去 Release 页面下载。
 */
@Composable
fun AboutScreen(
    viewModel: AboutViewModel,
    currentVersionName: String,
    onOpenLicenses: () -> Unit,
    onOpenTermsOfService: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalSchoolHelpTheme.current
    val context = LocalContext.current
    val updateState by viewModel.updateCheckState.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
    ) {
        SectionHeader(enLabel = "ABOUT", cnTitle = "关于")

        EndfieldPanel(moduleCode = "SYS // 04", modifier = Modifier.fillMaxWidth().padding(top = 20.dp)) {
            Text("校园帮")
            Text("当前版本：$currentVersionName", color = theme.textSecondary, modifier = Modifier.padding(top = 4.dp))

            SchoolHelpButton(
                text = when (updateState) {
                    UpdateCheckUiState.Checking -> "检查中…"
                    else -> "检查更新"
                },
                onClick = { viewModel.checkForUpdate(currentVersionName) },
                primary = false,
                modifier = Modifier.padding(top = 12.dp),
            )

            UpdateCheckResultText(updateState, onOpenRelease = { url ->
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            })
        }

        Text("变更日志", modifier = Modifier.padding(top = 28.dp))
        viewModel.changelog.forEach { entry ->
            ChangelogEntryRow(entry, modifier = Modifier.padding(top = 12.dp))
        }

        Text("开源许可证", modifier = Modifier.padding(top = 28.dp))
        Text(
            "本应用使用的全部开源依赖库及其许可证，编译时自动生成，不会漏掉。",
            color = theme.textSecondary,
            modifier = Modifier.padding(top = 4.dp),
        )
        SchoolHelpButton(
            text = "查看开源许可证",
            onClick = onOpenLicenses,
            primary = false,
            modifier = Modifier.padding(top = 8.dp),
        )

        Text("法律与合规", modifier = Modifier.padding(top = 28.dp))
        SchoolHelpButton(
            text = "用户使用协议",
            onClick = onOpenTermsOfService,
            primary = false,
            modifier = Modifier.padding(top = 8.dp),
        )
        SchoolHelpButton(
            text = "隐私政策",
            onClick = onOpenPrivacyPolicy,
            primary = false,
            modifier = Modifier.padding(top = 8.dp, bottom = 32.dp),
        )
    }
}

@Composable
private fun UpdateCheckResultText(state: UpdateCheckUiState, onOpenRelease: (String) -> Unit) {
    val theme = LocalSchoolHelpTheme.current
    when (state) {
        UpdateCheckUiState.Idle, UpdateCheckUiState.Checking -> Unit
        UpdateCheckUiState.UpToDate -> Text(
            "已经是最新版本",
            color = theme.textSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
        UpdateCheckUiState.NoReleaseYet -> Text(
            "还没有发布过正式版本",
            color = theme.textSecondary,
            modifier = Modifier.padding(top = 8.dp),
        )
        is UpdateCheckUiState.UpdateAvailable -> Column(modifier = Modifier.padding(top = 8.dp)) {
            Text("发现新版本：${state.latestVersion}", color = theme.statusWarning)
            SchoolHelpButton(
                text = "去下载",
                onClick = { onOpenRelease(state.releaseUrl) },
                primary = false,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        is UpdateCheckUiState.Error -> Text(
            "检查更新失败：${state.message}",
            color = theme.statusError,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun ChangelogEntryRow(entry: ChangelogEntry, modifier: Modifier = Modifier) {
    val theme = LocalSchoolHelpTheme.current
    Column(modifier = modifier.fillMaxWidth()) {
        Text("${entry.version} · ${entry.date}", color = theme.textPrimary)
        entry.highlights.forEach { line ->
            Text("· $line", color = theme.textSecondary, modifier = Modifier.padding(top = 4.dp, start = 8.dp))
        }
    }
}
