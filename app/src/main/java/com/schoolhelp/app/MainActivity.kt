package com.schoolhelp.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import com.schoolhelp.app.core.designsystem.ArchiveTheme
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import com.schoolhelp.app.core.designsystem.SchoolHelpTheme
import com.schoolhelp.app.navigation.SchoolHelpNavHost

/**
 * 不再区分本地账号登录态——启动即直接进入主导航，设置页承载全部可配置项。
 *
 * Android 13+ 发通知需要运行时权限——AndroidManifest 里一直声明着
 * POST_NOTIFICATIONS，但从没在代码里请求过，导致电费低余额通知在新系统上
 * 永远不会弹出（系统直接静默拦截，不会报错，容易被忽略）。这里在启动时请求一次。
 */
class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* 用户的选择已经由系统记录，这里不需要额外处理 */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val container = (application as SchoolHelpApp).container

        requestNotificationPermissionIfNeeded()

        setContent {
            val darkModeConfig by container.settingsRepository.observeDarkModeConfig().collectAsState(initial = DarkModeConfig.FOLLOW_SYSTEM)
            val themeId by container.settingsRepository.observeThemeId().collectAsState(initial = ArchiveTheme.id)

            val resolvedDark = when (darkModeConfig) {
                DarkModeConfig.FOLLOW_SYSTEM -> isSystemInDarkTheme()
                DarkModeConfig.LIGHT -> false
                DarkModeConfig.DARK -> true
            }

            SchoolHelpTheme(themeId = themeId, darkTheme = resolvedDark) {
                SchoolHelpNavHost(container)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
