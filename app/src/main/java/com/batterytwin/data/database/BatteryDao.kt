package com.batterytwin.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BatteryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSample(sample: Sample)

    @Query("SELECT COUNT(*) FROM samples")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM samples ORDER BY ts DESC LIMIT :n")
    suspend fun lastN(n: Int): List<Sample>

    @Query("SELECT * FROM samples ORDER BY ts DESC LIMIT :n")
    fun observeLastN(n: Int): Flow<List<Sample>>

    @Query("DELETE FROM samples")
    suspend fun deleteAll()

    @Query("SELECT * FROM samples ORDER BY ts DESC")
    suspend fun getAll(): List<Sample>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChargeEvent(event: ChargeEvent)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlannedTask(task: PlannedTask)
}
