package com.partitionsoft.sentinelmonitor.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent

@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val deviceId: Int,
    val deviceType: String,
    val status: String,
    val timestamp: Long,
    val rawHex: String,
)

fun EventEntity.toDomain(): SecurityEvent = SecurityEvent(
    id = id,
    deviceId = deviceId,
    deviceType = try {
        DeviceType.valueOf(deviceType)
    } catch (_: Exception) {
        DeviceType.SMOKE
    },
    status = try {
        DeviceStatus.valueOf(status)
    } catch (_: Exception) {
        DeviceStatus.NORMAL
    },
    timestamp = timestamp,
    rawHex = rawHex,
)

fun SecurityEvent.toEntity(): EventEntity = EventEntity(
    id = id,
    deviceId = deviceId,
    deviceType = deviceType.name,
    status = status.name,
    timestamp = timestamp,
    rawHex = rawHex,
)
