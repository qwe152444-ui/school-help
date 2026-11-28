package com.schoolhelp.app.feature.settings.data

import com.schoolhelp.app.core.common.OnDataChanged
import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.datastore.PrefKeys
import com.schoolhelp.app.core.designsystem.ArchiveTheme
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * 全局外观设置——深浅模式跟随方式（三态）+ 选哪一套主题，两个独立维度，可任意组合。
 * [onDataChanged] 在改主题/深浅模式后调用一次，用来让桌面小组件的外观立刻跟着变，
 * 不用等下一次电费/课程表数据变化才顺带刷新。
 */
class SettingsRepository(
    private val prefs: AppPreferencesDataStore,
    private val onDataChanged: OnDataChanged = {},
) {

    fun observeDarkModeConfig(): Flow<DarkModeConfig> = prefs.flowOf(PrefKeys.THEME_DARK_MODE_CONFIG).map { stored ->
        stored?.let { runCatching { DarkModeConfig.valueOf(it) }.getOrNull() } ?: DarkModeConfig.FOLLOW_SYSTEM
    }

    suspend fun setDarkModeConfig(config: DarkModeConfig) {
        prefs.set(PrefKeys.THEME_DARK_MODE_CONFIG, config.name)
        onDataChanged()
    }

    fun observeThemeId(): Flow<String> = prefs.flowOf(PrefKeys.THEME_ID).map { it ?: ArchiveTheme.id }

    suspend fun setThemeId(id: String) {
        prefs.set(PrefKeys.THEME_ID, id)
        onDataChanged()
    }
}
