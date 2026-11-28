package com.schoolhelp.app.di

import android.content.Context
import com.schoolhelp.app.core.database.AppDatabase
import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.feature.electricity.data.ElectricityApi
import com.schoolhelp.app.feature.electricity.data.ElectricityConfigRepository
import com.schoolhelp.app.feature.electricity.data.ElectricityRepository
import com.schoolhelp.app.feature.focus.data.FocusRepository
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupRepository
import com.schoolhelp.app.feature.schedule.data.ScheduleRepository
import com.schoolhelp.app.feature.settings.data.SettingsRepository

/**
 * 轻量手写 DI 容器——项目规模小、功能数量不多，没有引入 Hilt/KSP 注解处理器，
 * 降低编译链路风险；各 Repository 仍然是数据的唯一入口，容器只负责把它们接起来。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    val preferencesDataStore: AppPreferencesDataStore by lazy { AppPreferencesDataStore(appContext) }
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val electricityApi: ElectricityApi by lazy { ElectricityApi() }
    val electricityConfigRepository: ElectricityConfigRepository by lazy { ElectricityConfigRepository(preferencesDataStore) }
    val electricityRepository: ElectricityRepository by lazy { ElectricityRepository(electricityApi, database.electricityDao()) }

    val scheduleRepository: ScheduleRepository by lazy { ScheduleRepository(database.courseDao()) }
    val scheduleGroupRepository: ScheduleGroupRepository by lazy { ScheduleGroupRepository(database.scheduleGroupDao(), preferencesDataStore) }
    val focusRepository: FocusRepository by lazy { FocusRepository(database.focusDao()) }
    val settingsRepository: SettingsRepository by lazy { SettingsRepository(preferencesDataStore) }
}
