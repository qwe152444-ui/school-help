package com.schoolhelp.app.feature.schedule.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.feature.schedule.data.CourseEntity
import com.schoolhelp.app.feature.schedule.data.CourseSource
import com.schoolhelp.app.feature.schedule.data.ScheduleIcsCodec
import com.schoolhelp.app.feature.schedule.data.ScheduleJsonCodec
import com.schoolhelp.app.feature.schedule.data.ScheduleRepository
import com.schoolhelp.app.feature.schedule.data.SemesterConfigRepository
import com.schoolhelp.app.feature.schedule.data.WeekCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** JSON 导入的结果摘要——课程数量 + 是否顺带识别并写入了学期开始日期（拾光课程表格式会带）。 */
data class JsonImportSummary(
    val courseCount: Int,
    val semesterStartAutoSet: Boolean,
)

data class ScheduleUiState(
    val courses: List<CourseEntity> = emptyList(),
    val semesterStartMillis: Long? = null,
    /** 相对"真实当前周"的偏移量，0 = 本周，由左右切换周次按钮调整。 */
    val weekOffset: Int = 0,
) {
    /** 真实的"今天"所在周次；没配置学期开始日期时统一按第 1 周处理。 */
    fun realCurrentWeek(nowMillis: Long): Int =
        semesterStartMillis?.let { WeekCalculator.computeWeekNumber(it, nowMillis) } ?: 1

    fun displayedWeek(nowMillis: Long): Int = (realCurrentWeek(nowMillis) + weekOffset).coerceAtLeast(1)
}

class ScheduleViewModel(
    private val repository: ScheduleRepository,
    private val semesterConfigRepository: SemesterConfigRepository,
) : ViewModel() {

    private val _weekOffset = MutableStateFlow(0)

    val uiState: StateFlow<ScheduleUiState> = combine(
        repository.observeCourses(),
        semesterConfigRepository.observeSemesterStartMillis(),
        _weekOffset,
    ) { courses, semesterStart, offset ->
        ScheduleUiState(courses = courses, semesterStartMillis = semesterStart, weekOffset = offset)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ScheduleUiState())

    fun goToPreviousWeek() {
        _weekOffset.value -= 1
    }

    fun goToNextWeek() {
        _weekOffset.value += 1
    }

    fun resetToCurrentWeek() {
        _weekOffset.value = 0
    }

    fun setSemesterStart(millis: Long) {
        viewModelScope.launch { semesterConfigRepository.setSemesterStartMillis(millis) }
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
                val result = ScheduleJsonCodec.decode(json, System.currentTimeMillis())
                repository.replaceImported(result.courses)
                val semesterAutoSet = result.semesterStartMillis?.let {
                    semesterConfigRepository.setSemesterStartMillis(it)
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
                val courses = ScheduleIcsCodec.decode(ics, System.currentTimeMillis())
                repository.replaceImported(courses)
                onResult(Result.success(courses.size))
            } catch (e: Exception) {
                onResult(Result.failure(e))
            }
        }
    }

    /** 把本机全部课程导出成备份 JSON——直接转发给 Repository，由 UI 层自己决定存去哪。 */
    suspend fun exportAllAsJson(): String = repository.exportAllAsJson()
}
