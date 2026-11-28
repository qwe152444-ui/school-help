package com.schoolhelp.app.feature.electricity.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * 电费余额的一次查询快照——真实数据来自安徽工程大学宿舍电费查询接口
 * （详见 电费查询接口说明.md 与随附的 查电费.py 参考实现），不编造任何字段。
 *
 * 学校接口只返回"当前余额"这一个快照，没有逐笔用电/缴费明细，
 * 所以"用电记录"在本应用里是这些快照按时间排列的历史，不是学校账单明细——
 * 这一点在 UI 文案里需要向用户说清楚。
 */
@Entity(tableName = "electricity_snapshot")
data class ElectricitySnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val buildingId: String,
    val buildingName: String,
    val roomId: String,
    val balanceYuan: Double?,
    val retCode: String,
    val rawMessage: String,
    val isSuccess: Boolean,
    val fetchedAtMillis: Long,
)

@Dao
interface ElectricityDao {

    @Insert
    suspend fun insert(snapshot: ElectricitySnapshotEntity)

    @Query(
        "SELECT * FROM electricity_snapshot WHERE buildingId = :buildingId AND roomId = :roomId " +
            "ORDER BY fetchedAtMillis DESC LIMIT 1",
    )
    fun observeLatest(buildingId: String, roomId: String): Flow<ElectricitySnapshotEntity?>

    @Query(
        "SELECT * FROM electricity_snapshot WHERE buildingId = :buildingId AND roomId = :roomId " +
            "ORDER BY fetchedAtMillis DESC LIMIT :limit",
    )
    fun observeHistory(buildingId: String, roomId: String, limit: Int): Flow<List<ElectricitySnapshotEntity>>

    /** 按时间范围取历史快照（升序），给图表用——固定条数的 limit 查询在用户手动多次查询的情况下
     * 可能覆盖不到想要的天数范围，按时间窗口查询更稳妥。 */
    @Query(
        "SELECT * FROM electricity_snapshot WHERE buildingId = :buildingId AND roomId = :roomId " +
            "AND fetchedAtMillis >= :sinceMillis ORDER BY fetchedAtMillis ASC",
    )
    fun observeSince(buildingId: String, roomId: String, sinceMillis: Long): Flow<List<ElectricitySnapshotEntity>>

    @Query(
        "SELECT * FROM electricity_snapshot WHERE buildingId = :buildingId AND roomId = :roomId " +
            "ORDER BY fetchedAtMillis DESC LIMIT 1",
    )
    suspend fun latestOnce(buildingId: String, roomId: String): ElectricitySnapshotEntity?

    @Query("DELETE FROM electricity_snapshot WHERE fetchedAtMillis < :beforeMillis")
    suspend fun deleteOlderThan(beforeMillis: Long)
}
