package com.schoolhelp.app.feature.schedule.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.CourseSource
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupEntity
import com.schoolhelp.app.feature.schedule.data.ScheduleGroupRepository
import com.schoolhelp.app.feature.schedule.data.ScheduleIcsCodec
import com.schoolhelp.app.feature.schedule.data.ScheduleJsonCodec
import com.schoolhelp.app.feature.schedule.data.ScheduleRepository
import com.schoolhelp.app.feature.schedule.data.WeekCalculator
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** JSON 导入的结果摘要——课程数量 + 是否顺带识别并写入了学期开始日期（拾光课程表格式会带）。 */
data class JsonImportSummary(
    val courseCount: Int,
    val semesterStartAutoSet: Boolean,
)

data class ScheduleUiState(
    val groups: List<ScheduleGroupEntity> = emptyList(),
    val activeGroupId: Long = 0L,
    val courses: List<CourseEntity> = emptyList(),
    /** 相对"真实当前周"的偏移量，0 = 本周，由左右切换周次按钮调整。 */
    val weekOffset: Int = 0,
) {
    val activeGroup: ScheduleGroupEntity? get() = groups.firstOrNull { it.id == activeGroupId }

    /** 真实的"今天"所在周次；没配置学期开始日期时统一按第 1 周处理。 */
    fun realCurrentWeek(nowMillis: Long): Int =
        activeGroup?.semesterStartMillis?.let { WeekCalculator.computeWeekNumber(it, nowMillis) } ?: 1

    fun displayedWeek(nowMillis: Long): Int = (realCurrentWeek(nowMillis) + weekOffset).coerceAtLeast(1)

    /** 至少保留一个分组——只有大于 1 个分组时才允许删除。 */
    val canDeleteActiveGroup: Boolean get() = groups.size > 1
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScheduleViewModel(
    private val repository: ScheduleRepository,
    private val groupRepository: ScheduleGroupRepository,
) : ViewModel() {

    private val _weekOffset = MutableStateFlow(0)

    private val activeGroupId: StateFlow<Long> = groupRepository.observeActiveGroupId()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val uiState: StateFlow<ScheduleUiState> = combine(
        groupRepository.observeGroups(),
        groupRepository.observeActiveGroupId(),
        _weekOffset,
    ) { groups, activeId, offset -> Triple(groups, activeId, offset) }
        .flatMapLatest { (groups, activeId, offset) ->
            repository.observeCourses(activeId).map { courses ->
                ScheduleUiState(groups = groups, activeGroupId = activeId, courses = courses, weekOffset = offset)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleUiState())

    fun goToPreviousWeek() {
        _weekOffset.value -= 1
    }

    fun goToNextWeek() {
        _weekOffset.value += 1
    }

    fun resetToCurrentWeek() {
        _weekOffset.value = 0
    }

    /** 周次快速跳转——直接定位到某个绝对周数（比如点"第13周"弹出的面板里选的那个）。 */
    fun jumpToWeek(targetWeek: Int, nowMillis: Long) {
        val real = uiState.value.realCurrentWeek(nowMillis)
        _weekOffset.value = targetWeek - real
    }

    /** 给 HorizontalPager 滑动手势用——直接设置偏移量，和 goToPreviousWeek/NextWeek 的 ±1 不同。 */
    fun setWeekOffset(offset: Int) {
        _weekOffset.value = offset
    }

    fun switchGroup(groupId: Long) {
        viewModelScope.launch {
            groupRepository.setActiveGroupId(groupId)
            resetToCurrentWeek()
        }
    }

    fun createGroup(name: String, onCreated: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val trimmed = name.trim().ifBlank { groupRepository.suggestNewGroupName() }
            val id = groupRepository.createGroup(trimmed)
            groupRepository.setActiveGroupId(id)
            onCreated(id)
        }
    }

    fun renameGroup(groupId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { groupRepository.renameGroup(groupId, newName.trim()) }
    }

    /** @param onResult true = 删除成功；false = 被拒绝（只剩这一个分组了）。 */
    fun deleteGroup(groupId: Long, onResult: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val deleted = groupRepository.deleteGroup(groupId)
            if (deleted) repository.deleteAllInGroup(groupId)
            onResult(deleted)
        }
    }

    /** 学期开始日期现在在"管理课表"弹窗里按分组单独设置，不再限定为当前激活分组。 */
    fun setSemesterStart(groupId: Long, millis: Long) {
        viewModelScope.launch { groupRepository.setSemesterStart(groupId, millis) }
    }

    fun addCourse(
        name: String,
        teacher: String,
        location: String,
        dayOfWeek: Int,
        startPeriod: Int,
        endPeriod: Int,
        weeks: String,
        colorHex: String,
    ) {
        viewModelScope.launch {
            repository.addCourse(
                CourseEntity(
                    name = name,
                    teacher = teacher,
                    location = location,
                    dayOfWeek = dayOfWeek,
                    startPeriod = startPeriod,
                    endPeriod = endPeriod,
                    weeks = weeks,
                    colorHex = colorHex,
                    source = CourseSource.MANUAL,
                    createdAtMillis = System.currentTimeMillis(),
                    groupId = activeGroupId.value,
                ),
            )
        }
    }

    fun deleteCourse(course: CourseEntity) {
        viewModelScope.launch { repository.deleteCourse(course) }
    }

    fun importJson(json: String, onResult: (Result<JsonImportSummary>) -> Unit) {
        viewModelScope.launch {
            try {
                val groupId = activeGroupId.value
                val result = ScheduleJsonCodec.decode(json, System.currentTimeMillis())
                repository.replaceImported(groupId, result.courses)
                val semesterAutoSet = result.semesterStartMillis?.let {
                    groupRepository.setSemesterStart(groupId, it)
                    true
                } ?: false
                onResult(Result.success(JsonImportSummary(result.courses.size, semesterAutoSet)))
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    fun importIcs(ics: String, onResult: (Result<Int>) -> Unit) {
        viewModelScope.launch {
            try {
                val groupId = activeGroupId.value
                val courses = ScheduleIcsCodec.decode(ics, System.currentTimeMillis())
                repository.replaceImported(groupId, courses)
                onResult(Result.success(courses.size))
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    /** 把当前分组的课程导出成备份 JSON——直接转发给 Repository，由 UI 层自己决定存去哪。 */
    suspend fun exportActiveGroupAsJson(): String = repository.exportGroupAsJson(activeGroupId.value)
}
