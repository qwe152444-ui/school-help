package com.schoolhelp.app.core.widget

import android.content.Context
import android.content.res.Configuration
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import com.schoolhelp.app.core.designsystem.ThemeRegistry
import com.schoolhelp.app.core.designsystem.ThemeVariantSpec
import com.schoolhelp.app.di.AppContainer
import kotlinx.coroutines.flow.first

/**
 * 小组件外观跟随 App 当前选的主题——Glance 是独立于 Compose 应用 UI 的另一套渲染系统，
 * 不能直接读 [com.schoolhelp.app.core.designsystem.LocalSchoolHelpTheme]（那是 Compose
 * CompositionLocal，Glance 的组合树里没有），所以这里单独从同一份 DataStore 配置重新解析一次。
 *
 * "跟随系统"深浅模式在 Glance 里拿不到 isSystemInDarkTheme() composable，改用
 * Configuration.uiMode 判断，和 Activity 里 Compose 用的逻辑结果应当一致。
 */
object WidgetTheme {

    suspend fun resolve(context: Context, container: AppContainer): ThemeVariantSpec {
        val themeId = container.settingsRepository.observeThemeId().first()
        val darkModeConfig = container.settingsRepository.observeDarkModeConfig().first()
        val systemDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (darkModeConfig) {
            DarkModeConfig.FOLLOW_SYSTEM -> systemDark
            DarkModeConfig.LIGHT -> false
            DarkModeConfig.DARK -> true
        }
        val definition = ThemeRegistry.findById(themeId)
        return if (dark) definition.dark else definition.light
    }
}
