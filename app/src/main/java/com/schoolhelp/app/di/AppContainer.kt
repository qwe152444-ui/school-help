package com.schoolhelp.app.di

import android.content.Context
import com.schoolhelp.app.core.database.AppDatabase
import com.schoolhelp.app.core.datastore.AppPreferencesDataStore
import com.schoolhelp.app.core.widget.WidgetUpdater
import com.schoolhelp.app.core.update.UpdateChecker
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
 *
 * 电费/课程表/课表分组/外观设置这四个 Repository 都接了一个 onDataChanged 回调，
 * 写操作成功后触发桌面小组件刷新（见 [WidgetUpdater]）——这是数据层唯一和 UI 框架
 * 打交道的地方，回调类型本身是通用的（见 core/common/DataChangeNotifier.kt），
 * 不要求 Repository 知道"小组件"这个概念，只有这里把具体实现接上去。
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val requestWidgetUpdate: suspend () -> Unit = { WidgetUpdater.requestUpdate(appContext) }

    val preferencesDataStore: AppPreferencesDataStore by lazy { AppPreferencesDataStore(appContext) }
    val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val electricityApi: ElectricityApi by lazy { ElectricityApi() }
    val electricityConfigRepository: ElectricityConfigRepository by lazy { ElectricityConfigRepository(preferencesDataStore) }
    val electricityRepository: ElectricityRepository by lazy {
        ElectricityRepository(electricityApi, database.electricityDao(), onDataChanged = requestWidgetUpdate)
    }

    val scheduleRepository: ScheduleRepository by lazy {
        ScheduleRepository(database.courseDao(), onDataChanged = requestWidgetUpdate)
    }
    val scheduleGroupRepository: ScheduleGroupRepository by lazy {
        ScheduleGroupRepository(database.scheduleGroupDao(), preferencesDataStore, onDataChanged = requestWidgetUpdate)
    }
    val focusRepository: FocusRepository by lazy { FocusRepository(database.focusDao()) }
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(preferencesDataStore, onDataChanged = requestWidgetUpdate)
    }

    val updateChecker: UpdateChecker by lazy { UpdateChecker() }
}
