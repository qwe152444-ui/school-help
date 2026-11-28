package com.schoolhelp.app.feature.focus.data

import kotlinx.coroutines.flow.Flow

class FocusRepository(private val dao: FocusDao) {

    fun observeRecentSessions(): Flow<List<FocusSessionEntity>> = dao.observeRecent()

    /** @param sinceMillis 统计从这个时间点（含）到现在累计的分钟数，调用处传当天/当周的起始时间。 */
    fun observeTotalMinutesSince(sinceMillis: Long): Flow<Int> = dao.observeTotalMinutesSince(sinceMillis)

    suspend fun recordSession(startedAtMillis: Long, durationMinutes: Int, completed: Boolean, note: String = "") {
        dao.insert(FocusSessionEntity(startedAtMillis = startedAtMillis, durationMinutes = durationMinutes, completed = completed, note = note))
    }
}
