package com.partitionsoft.sentinelmonitor.presentation

import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityDevice
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent
import com.partitionsoft.sentinelmonitor.domain.repository.SecurityRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeSecurityRepository : SecurityRepository {
    val devicesFlow = MutableStateFlow<List<SecurityDevice>>(emptyList())
    val eventsFlow = MutableStateFlow<List<SecurityEvent>>(emptyList())
    var isMonitoringStarted = false

    override fun observeDevices(): Flow<List<SecurityDevice>> = devicesFlow.asStateFlow()
    override fun observeEvents(): Flow<List<SecurityEvent>> = eventsFlow.asStateFlow()
    override fun startMonitoring() {
        isMonitoringStarted = true
    }
    override suspend fun simulatePacket(deviceId: Int, type: DeviceType, status: DeviceStatus) {}
}

@OptIn(ExperimentalCoroutinesApi::class)
class MonitoringViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun init_startsMonitoringImmediately() = runTest(testDispatcher) {
        val fakeRepo = FakeSecurityRepository()
        MonitoringViewModel(fakeRepo)

        assertTrue(fakeRepo.isMonitoringStarted)
    }

    @Test
    fun uiState_combinesDevicesAndEvents_andCalculatesActiveAlarmCount() = runTest(testDispatcher) {
        val fakeRepo = FakeSecurityRepository()
        val viewModel = MonitoringViewModel(fakeRepo)

        val testScope = TestScope(testDispatcher)
        val collectJob = testScope.launch {
            viewModel.uiState.collect {}
        }

        fakeRepo.devicesFlow.value = listOf(
            SecurityDevice(id = 1, type = DeviceType.SMOKE, status = DeviceStatus.ALARM),
            SecurityDevice(id = 2, type = DeviceType.MOTION, status = DeviceStatus.NORMAL),
        )
        fakeRepo.eventsFlow.value = listOf(
            SecurityEvent(
                id = 1L,
                deviceId = 1,
                deviceType = DeviceType.SMOKE,
                status = DeviceStatus.ALARM,
                timestamp = 1000L,
                rawHex = "AA 00 01 01 01 AD",
            ),
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.devices.size)
        assertEquals(1, state.recentEvents.size)
        assertEquals(1, state.activeAlarmCount)
        assertTrue(state.isMonitoring)

        collectJob.cancel()
    }
}
