package com.partitionsoft.sentinelmonitor.domain.model

data class SecurityEvent(
    val id: Long = 0L,
    val deviceId: Int,
    val deviceType: DeviceType,
    val status: DeviceStatus,
    val timestamp: Long,
    val rawHex: String,
)
