package com.partitionsoft.sentinelmonitor.domain.repository

import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityDevice
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent
import kotlinx.coroutines.flow.Flow

interface SecurityRepository {
    fun observeDevices(): Flow<List<SecurityDevice>>
    fun observeEvents(): Flow<List<SecurityEvent>>
    fun startMonitoring()
    suspend fun simulatePacket(deviceId: Int, type: DeviceType, status: DeviceStatus)
}
