package com.schoolhelp.app.feature.focus.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/** 专注学习模式的一次番茄钟记录——本地独立功能，不依赖离线优先的网络缓存模式。 */
@Entity(tableName = "focus_session")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAtMillis: Long,
    val durationMinutes: Int,
    val completed: Boolean,
    val note: String = "",
)

@Dao
interface FocusDao {

    @Insert
    suspend fun insert(session: FocusSessionEntity): Long

    @Query("SELECT * FROM focus_session ORDER BY startedAtMillis DESC LIMIT 50")
    fun observeRecent(): Flow<List<FocusSessionEntity>>

    @Query(
        "SELECT COALESCE(SUM(durationMinutes), 0) FROM focus_session " +
            "WHERE completed = 1 AND startedAtMillis >= :sinceMillis",
    )
    fun observeTotalMinutesSince(sinceMillis: Long): Flow<Int>
}
