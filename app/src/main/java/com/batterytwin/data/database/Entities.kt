package com.batterytwin.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "samples")
data class Sample(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ts: Long,
    val level: Int,
    val currentUa: Long,
    val chargeCounterUah: Long,
    val voltageMv: Int,
    val tempDeciC: Int,
    val plugged: Int,
    val screenOn: Boolean,
    val brightness: Int,
    val netType: String,
    val thermalStatus: Int,
    val topApp: String?
)

@Entity(tableName = "charge_events")
data class ChargeEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val plugInTs: Long,
    val plugOutTs: Long? = null,
    val startLevel: Int,
    val endLevel: Int? = null
)

@Entity(tableName = "planned_tasks")
data class PlannedTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val startTs: Long,
    val durationMin: Int
)
