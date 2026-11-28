package com.schoolhelp.app.feature.focus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schoolhelp.app.core.common.DateBoundaries
import com.schoolhelp.app.feature.focus.data.FocusSessionEntity
import com.schoolhelp.app.feature.focus.data.FocusRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FocusTimerState(
    val totalSeconds: Int = 25 * 60,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
)

data class FocusStatsState(
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
)

/** 专注模式计时器——纯本地状态机，完成或放弃时各写一条记录；统计口径只数"完成"的那部分时长。 */
class FocusViewModel(private val repository: FocusRepository) : ViewModel() {

    private val _timerState = MutableStateFlow(FocusTimerState())
    val timerState: StateFlow<FocusTimerState> = _timerState.asStateFlow()

    val statsState: StateFlow<FocusStatsState> = combine(
        repository.observeTotalMinutesSince(DateBoundaries.startOfTodayMillis()),
        repository.observeTotalMinutesSince(DateBoundaries.startOfThisWeekMillis()),
    ) { today, week -> FocusStatsState(todayMinutes = today, weekMinutes = week) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FocusStatsState())

    /** 单次专注记录列表——之前只汇总成两个数字，具体哪一次完成/放弃了完全看不到。 */
    val recentSessions: StateFlow<List<FocusSessionEntity>> = repository.observeRecentSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var sessionStartedAt: Long = 0L
    private var tickerJob: kotlinx.coroutines.Job? = null

    fun start(totalMinutes: Int = 25) {
        if (_timerState.value.isRunning) return
        val totalSeconds = totalMinutes * 60
        sessionStartedAt = System.currentTimeMillis()
        _timerState.value = FocusTimerState(totalSeconds = totalSeconds, remainingSeconds = totalSeconds, isRunning = true)

        tickerJob = viewModelScope.launch {
            while (isActive && _timerState.value.remainingSeconds > 0) {
                delay(1_000)
                val remaining = _timerState.value.remainingSeconds - 1
                _timerState.value = _timerState.value.copy(remainingSeconds = remaining)
            }
            if (_timerState.value.remainingSeconds <= 0) {
                finish(completed = true)
            }
        }
    }

    fun cancel() {
        if (!_timerState.value.isRunning) return
        finish(completed = false)
    }

    private fun finish(completed: Boolean) {
        tickerJob?.cancel()
        val elapsedMinutes = ((_timerState.value.totalSeconds - _timerState.value.remainingSeconds) / 60).coerceAtLeast(1)
        viewModelScope.launch {
            repository.recordSession(sessionStartedAt, elapsedMinutes, completed)
        }
        _timerState.value = _timerState.value.copy(isRunning = false)
    }
}
