package com.partitionsoft.sentinelmonitor.presentation

import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.SecurityDevice
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent

data class MonitoringUiState(
    val devices: List<SecurityDevice> = emptyList(),
    val recentEvents: List<SecurityEvent> = emptyList(),
    val isMonitoring: Boolean = false,
) {
    val activeAlarmCount: Int
        get() = devices.count { it.status == DeviceStatus.ALARM }
}
