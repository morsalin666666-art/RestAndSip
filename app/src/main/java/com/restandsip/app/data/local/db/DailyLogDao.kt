package com.restandsip.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyLogDao {

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    fun observeLogByDate(dateKey: String): Flow<DailyLogEntity?>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getLogByDate(dateKey: String): DailyLogEntity?

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC LIMIT :limitDays")
    fun observeRecentLogs(limitDays: Int): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs WHERE isSynced = 0 ORDER BY dateKey ASC")
    suspend fun getUnsyncedLogs(): List<DailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLogs(logs: List<DailyLogEntity>)

    @Query("UPDATE daily_logs SET isSynced = 1 WHERE dateKey IN (:dateKeys)")
    suspend fun markSynced(dateKeys: List<String>)

    @Query("SELECT * FROM water_intake_entries WHERE dateKey = :dateKey ORDER BY timestampEpochMs DESC")
    fun observeWaterEntriesForDate(dateKey: String): Flow<List<WaterIntakeEntryEntity>>

    @Query("SELECT * FROM water_intake_entries WHERE dateKey = :dateKey ORDER BY timestampEpochMs DESC, id DESC LIMIT 1")
    suspend fun getLatestWaterEntryForDate(dateKey: String): WaterIntakeEntryEntity?

    @Insert
    suspend fun insertWaterEntry(entry: WaterIntakeEntryEntity): Long

    @Query("DELETE FROM water_intake_entries WHERE id = :id")
    suspend fun deleteWaterEntryById(id: Long)
}
