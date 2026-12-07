package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AuraCycleDao {
    @Query("SELECT * FROM period_cycles ORDER BY startDate ASC")
    fun observePeriods(): Flow<List<PeriodCycleEntity>>

    @Query("SELECT * FROM period_cycles ORDER BY startDate ASC")
    suspend fun getAllPeriods(): List<PeriodCycleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriod(period: PeriodCycleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeriods(periods: List<PeriodCycleEntity>)

    @Update
    suspend fun updatePeriod(period: PeriodCycleEntity)

    @Query("DELETE FROM period_cycles WHERE id = :id")
    suspend fun deletePeriodById(id: Long)

    @Query("DELETE FROM period_cycles")
    suspend fun deleteAllPeriods()

    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    fun observeAllDailyLogs(): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY date DESC")
    suspend fun getAllDailyLogs(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE date = :date LIMIT 1")
    suspend fun getDailyLog(date: String): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLog(log: DailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDailyLogs(logs: List<DailyLogEntity>)

    @Query("DELETE FROM daily_logs")
    suspend fun deleteAllDailyLogs()
}
