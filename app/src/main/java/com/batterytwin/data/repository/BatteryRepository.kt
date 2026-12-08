package com.batterytwin.data.repository

import com.batterytwin.data.database.BatteryDao
import com.batterytwin.data.database.ChargeEvent
import com.batterytwin.data.database.PlannedTask
import com.batterytwin.data.database.Sample
import kotlinx.coroutines.flow.Flow

class BatteryRepository(private val batteryDao: BatteryDao) {

    suspend fun insertSample(sample: Sample) = batteryDao.insertSample(sample)

    fun observeCount(): Flow<Int> = batteryDao.observeCount()

    fun observeLastN(n: Int): Flow<List<Sample>> = batteryDao.observeLastN(n)

    suspend fun lastN(n: Int): List<Sample> = batteryDao.lastN(n)

    suspend fun getAllSamplesSync(): List<Sample> = batteryDao.getAll()

    suspend fun deleteAllSamples() = batteryDao.deleteAll()

    suspend fun insertChargeEvent(event: ChargeEvent) = batteryDao.insertChargeEvent(event)

    suspend fun insertPlannedTask(task: PlannedTask) = batteryDao.insertPlannedTask(task)
}
