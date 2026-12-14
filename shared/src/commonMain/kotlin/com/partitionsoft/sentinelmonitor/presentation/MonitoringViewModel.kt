package com.partitionsoft.sentinelmonitor.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.repository.SecurityRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MonitoringViewModel(
    private val repository: SecurityRepository,
) : ViewModel() {

    init {
        repository.startMonitoring()
    }

    val uiState: StateFlow<MonitoringUiState> = combine(
        repository.observeDevices(),
        repository.observeEvents(),
    ) { devices, events ->
        MonitoringUiState(
            devices = devices,
            recentEvents = events,
            isMonitoring = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MonitoringUiState(isMonitoring = true),
    )

    fun triggerTestAlarm(deviceId: Int = 1) {
        viewModelScope.launch {
            repository.simulatePacket(deviceId, DeviceType.SMOKE, DeviceStatus.ALARM)
        }
    }

    fun triggerTestNormal(deviceId: Int = 1) {
        viewModelScope.launch {
            repository.simulatePacket(deviceId, DeviceType.SMOKE, DeviceStatus.NORMAL)
        }
    }
}
