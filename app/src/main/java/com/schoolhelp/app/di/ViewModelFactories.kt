package com.schoolhelp.app.di

import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.schoolhelp.app.feature.electricity.ui.ElectricityViewModel
import com.schoolhelp.app.feature.focus.ui.FocusViewModel
import com.schoolhelp.app.feature.about.ui.AboutViewModel
import com.schoolhelp.app.feature.home.ui.HomeViewModel
import com.schoolhelp.app.feature.schedule.ui.ScheduleViewModel
import com.schoolhelp.app.feature.settings.ui.SettingsViewModel

/**
 * 不用 Hilt 的情况下，用 androidx.lifecycle 自带的 viewModelFactory DSL 手写工厂，
 * 每个 ViewModel 的构造参数直接从 [AppContainer] 取，装配入口只有这一处。
 */
fun appViewModelFactory(container: AppContainer) = viewModelFactory {
    initializer { HomeViewModel(container.electricityRepository, container.electricityConfigRepository, container.scheduleRepository, container.scheduleGroupRepository) }
    initializer { ElectricityViewModel(container.electricityRepository, container.electricityConfigRepository) }
    initializer { ScheduleViewModel(container.scheduleRepository, container.scheduleGroupRepository) }
    initializer { FocusViewModel(container.focusRepository) }
    initializer { SettingsViewModel(container.electricityConfigRepository, container.settingsRepository) }
    initializer { AboutViewModel(container.updateChecker) }
}
