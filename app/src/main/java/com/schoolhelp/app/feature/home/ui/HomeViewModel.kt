package com.schoolhelp.app.feature.home.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.feature.electricity.data.DormConfig
import com.schoolhelp.app.feature.electricity.data.ElectricityConfigRepository
import com.schoolhelp.app.feature.electricity.data.ElectricityRepository
import com.schoolhelp.app.feature.electricity.data.ElectricitySnapshotEntity
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupRepository
import com.schoolhelp.app.feature.schedule.data.ScheduleRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

data class HomeUiState(
    val electricityBalance: ElectricitySnapshotEntity? = null,
    val dormConfigured: Boolean = false,
    val todayCourses: List<CourseEntity> = emptyList(),
)

/**
 * 首页——把电费余额、今日课程聚合展示；校园卡暂停期间不在首页展示任何编造数据。
 * 多套课表分组上线后，"今日课程"只读当前激活的那个分组，切换分组后首页跟着变。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    electricityRepository: ElectricityRepository,
    electricityConfigRepository: ElectricityConfigRepository,
    scheduleRepository: ScheduleRepository,
    scheduleGroupRepository: ScheduleGroupRepository,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> = electricityConfigRepository.observeDormConfig()
        .flatMapLatest { config: DormConfig ->
            combine(
                electricityRepository.observeLatest(config),
                scheduleGroupRepository.observeActiveGroupId()
                    .flatMapLatest { groupId -> scheduleRepository.observeCourses(groupId) },
            ) { latest, courses ->
                HomeUiState(
                    electricityBalance = latest,
                    dormConfigured = config.isConfigured,
                    todayCourses = courses.filter { it.dayOfWeek == todayDayOfWeek() },
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    private fun todayDayOfWeek(): Int {
        val raw = Calendar.getInstance().get(Calendar.DAY_OF_WEEK) // 1=周日...7=周六
        return ((raw + 5) % 7) + 1 // 转换成 1=周一...7=周日
    }
}
