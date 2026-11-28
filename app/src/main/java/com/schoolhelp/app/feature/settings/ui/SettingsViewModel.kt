package com.schoolhelp.app.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.core.designsystem.DarkModeConfig
import com.schoolhelp.app.feature.electricity.data.BuildingCatalog
import com.schoolhelp.app.core.designsystem.ThemeRegistry
import com.schoolhelp.app.feature.electricity.data.DormConfig
import com.schoolhelp.app.feature.schedule.data.SemesterConfigRepository
import com.schoolhelp.app.feature.electricity.data.ElectricityConfigRepository
import com.schoolhelp.app.feature.settings.data.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val electricityConfigRepository: ElectricityConfigRepository,
    private val settingsRepository: SettingsRepository,
    private val semesterConfigRepository: SemesterConfigRepository,
) : ViewModel() {

    val dormConfig: StateFlow<DormConfig> = electricityConfigRepository.observeDormConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DormConfig.EMPTY)

    val lowBalanceThreshold: StateFlow<Double> = electricityConfigRepository.observeLowBalanceThreshold()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ElectricityConfigRepository.DEFAULT_LOW_BALANCE_THRESHOLD)

    val darkModeConfig: StateFlow<DarkModeConfig> = settingsRepository.observeDarkModeConfig()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DarkModeConfig.FOLLOW_SYSTEM)

    val themeId: StateFlow<String> = settingsRepository.observeThemeId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeRegistry.all().first().id)

    val semesterStartMillis: StateFlow<Long?> = semesterConfigRepository.observeSemesterStartMillis()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val knownBuildings = BuildingCatalog.knownBuildings

    fun setDormConfig(buildingId: String, buildingName: String, roomId: String) {
        viewModelScope.launch {
            electricityConfigRepository.setDormConfig(DormConfig(buildingId, buildingName, roomId))
        }
    }

    fun setLowBalanceThreshold(yuan: Double) {
        viewModelScope.launch { electricityConfigRepository.setLowBalanceThreshold(yuan) }
    }

    fun setDarkModeConfig(config: DarkModeConfig) {
        viewModelScope.launch { settingsRepository.setDarkModeConfig(config) }
    }

    fun setThemeId(id: String) {
        viewModelScope.launch { settingsRepository.setThemeId(id) }
    }

    fun setSemesterStart(millis: Long) {
        viewModelScope.launch { semesterConfigRepository.setSemesterStartMillis(millis) }
    }
}
