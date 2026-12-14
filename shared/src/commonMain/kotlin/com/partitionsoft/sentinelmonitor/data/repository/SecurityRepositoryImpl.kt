package com.partitionsoft.sentinelmonitor.data.repository

import com.partitionsoft.sentinelmonitor.data.local.dao.SecurityEventDao
import com.partitionsoft.sentinelmonitor.data.local.entity.toDomain
import com.partitionsoft.sentinelmonitor.data.local.entity.toEntity
import com.partitionsoft.sentinelmonitor.data.network.UdpPacketDataSource
import com.partitionsoft.sentinelmonitor.data.parser.PacketParser
import com.partitionsoft.sentinelmonitor.data.time.currentTimeMillis
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityDevice
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent
import com.partitionsoft.sentinelmonitor.domain.repository.SecurityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SecurityRepositoryImpl(
    private val udpPacketDataSource: UdpPacketDataSource,
    private val packetParser: PacketParser,
    private val securityEventDao: SecurityEventDao,
    private val scope: CoroutineScope,
    private val timeProvider: () -> Long = { currentTimeMillis() },
) : SecurityRepository {

    private val initialDevices = listOf(
        SecurityDevice(id = 1, type = DeviceType.SMOKE, status = DeviceStatus.NORMAL),
        SecurityDevice(id = 2, type = DeviceType.MOTION, status = DeviceStatus.NORMAL),
        SecurityDevice(id = 3, type = DeviceType.GLASS_BREAK, status = DeviceStatus.NORMAL),
    )

    private val _devices = MutableStateFlow<Map<Int, SecurityDevice>>(
        initialDevices.associateBy { it.id },
    )

    private var monitoringJob: Job? = null

    override fun observeDevices(): Flow<List<SecurityDevice>> =
        _devices.map { it.values.toList().sortedBy { device -> device.id } }

    override fun observeEvents(): Flow<List<SecurityEvent>> =
        securityEventDao.observeLatestEvents().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun startMonitoring() {
        if (monitoringJob != null && monitoringJob?.isActive == true) return

        monitoringJob = scope.launch {
            udpPacketDataSource.receivePackets().collect { rawBytes ->
                val parseResult = packetParser.parse(rawBytes, timestamp = timeProvider())
                parseResult.onSuccess { event ->
                    runCatching {
                        handleParsedEvent(event)
                    }.onFailure { e ->
                        if (e is CancellationException) throw e
                    }
                }
            }
        }
    }

    private suspend fun handleParsedEvent(event: SecurityEvent) {
        // 1. Atomically update in-memory state of active devices
        _devices.update { currentDevices ->
            val existing = currentDevices[event.deviceId]
            currentDevices + (event.deviceId to SecurityDevice(
                id = event.deviceId,
                type = existing?.type ?: event.deviceType,
                status = event.status,
                lastSeenTimestamp = event.timestamp,
            ))
        }

        // 2. Persist event into Room SQLite database (Single Source of Truth)
        securityEventDao.insert(event.toEntity())
    }

    override suspend fun simulatePacket(deviceId: Int, type: DeviceType, status: DeviceStatus) {
        val rawBytes = packetParser.buildPacket(deviceId, type, status)
        udpPacketDataSource.sendPacket(rawBytes)
    }
}
