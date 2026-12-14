package com.partitionsoft.sentinelmonitor.domain.model

data class SecurityDevice(
    val id: Int,
    val type: DeviceType,
    val status: DeviceStatus,
    val lastSeenTimestamp: Long = 0L,
)
