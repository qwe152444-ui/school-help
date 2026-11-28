package com.schoolhelp.app.feature.settings.data

import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.datastore.PrefKeys
import com.schoolhelp.app.core.designsystem.ArchiveTheme
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** 全局外观设置——深浅模式跟随方式（三态） + 选哪一套主题，两个独立维度，可任意组合。 */
class SettingsRepository(private val prefs: AppPreferencesDataStore) {

    fun observeDarkModeConfig(): Flow<DarkModeConfig> = prefs.flowOf(PrefKeys.THEME_DARK_MODE_CONFIG).map { stored ->
        stored?.let { runCatching { DarkModeConfig.valueOf(it) }.getOrNull() } ?: DarkModeConfig.FOLLOW_SYSTEM
    }

    suspend fun setDarkModeConfig(config: DarkModeConfig) {
        prefs.set(PrefKeys.THEME_DARK_MODE_CONFIG, config.name)
    }

    fun observeThemeId(): Flow<String> = prefs.flowOf(PrefKeys.THEME_ID).map { it ?: ArchiveTheme.id }

    suspend fun setThemeId(id: String) {
        prefs.set(PrefKeys.THEME_ID, id)
    }
}
