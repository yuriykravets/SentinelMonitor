package com.partitionsoft.sentinelmonitor.data.repository

import com.partitionsoft.sentinelmonitor.data.local.dao.SecurityEventDao
import com.partitionsoft.sentinelmonitor.data.local.entity.EventEntity
import com.partitionsoft.sentinelmonitor.data.network.UdpPacketDataSource
import com.partitionsoft.sentinelmonitor.data.parser.PacketParser
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class FakeUdpPacketDataSource : UdpPacketDataSource {
    val incoming = MutableSharedFlow<ByteArray>()
    override fun receivePackets(): Flow<ByteArray> = incoming.asSharedFlow()
    override suspend fun sendPacket(bytes: ByteArray, host: String, targetPort: Int) {
        incoming.emit(bytes)
    }
}

class FakeSecurityEventDao : SecurityEventDao {
    private val events = MutableStateFlow<List<EventEntity>>(emptyList())
    var shouldThrowOnInsert = false

    override suspend fun insert(event: EventEntity): Long {
        if (shouldThrowOnInsert) {
            throw RuntimeException("Simulated SQLite error")
        }
        val newEvent = if (event.id == 0L) event.copy(id = (events.value.size + 1).toLong()) else event
        events.value = listOf(newEvent) + events.value
        return newEvent.id
    }

    override fun observeLatestEvents(): Flow<List<EventEntity>> = events.asStateFlow()

    override suspend fun getAllEvents(): List<EventEntity> = events.value

    override suspend fun clearAll() {
        events.value = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SecurityRepositoryTest {

    private val fakeDataSource = FakeUdpPacketDataSource()
    private val parser = PacketParser()
    private val fakeDao = FakeSecurityEventDao()

    @Test
    fun initialDevices_arePresentAndInNormalStatus() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repository = SecurityRepositoryImpl(
            udpPacketDataSource = fakeDataSource,
            packetParser = parser,
            securityEventDao = fakeDao,
            scope = testScope,
            timeProvider = { 1000L },
        )

        val devices = repository.observeDevices().first()
        assertEquals(3, devices.size)
        assertEquals(listOf(1, 2, 3), devices.map { it.id })
        assertEquals(listOf(DeviceStatus.NORMAL, DeviceStatus.NORMAL, DeviceStatus.NORMAL), devices.map { it.status })
    }

    @Test
    fun startMonitoring_receivesAlarmPacket_updatesDeviceStatusAndPersistsToDao() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repository = SecurityRepositoryImpl(
            udpPacketDataSource = fakeDataSource,
            packetParser = parser,
            securityEventDao = fakeDao,
            scope = testScope,
            timeProvider = { 5000L },
        )

        repository.startMonitoring()

        // Device 1, Type: SMOKE (0x01), Status: ALARM (0x01)
        // Checksum: (170 + 0 + 1 + 1 + 1) % 256 = 173 = 0xAD
        val alarmPacket = byteArrayOf(
            0xAA.toByte(),
            0x00,
            0x01,
            0x01,
            0x01,
            0xAD.toByte(),
        )

        fakeDataSource.incoming.emit(alarmPacket)

        val devices = repository.observeDevices().first()
        val device1 = devices.first { it.id == 1 }
        assertEquals(DeviceStatus.ALARM, device1.status)
        assertEquals(DeviceType.SMOKE, device1.type)
        assertEquals(5000L, device1.lastSeenTimestamp)

        // Verify event was saved to Room DAO and emitted reactively
        val events = repository.observeEvents().first()
        assertEquals(1, events.size)
        assertEquals(1, events[0].deviceId)
        assertEquals(DeviceStatus.ALARM, events[0].status)
        assertEquals("AA 00 01 01 01 AD", events[0].rawHex)
    }

    @Test
    fun startMonitoring_ignoresInvalidPacket() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repository = SecurityRepositoryImpl(
            udpPacketDataSource = fakeDataSource,
            packetParser = parser,
            securityEventDao = fakeDao,
            scope = testScope,
            timeProvider = { 5000L },
        )

        repository.startMonitoring()

        // Corrupted packet with invalid checksum
        val badPacket = byteArrayOf(0xAA.toByte(), 0x00, 0x01, 0x01, 0x01, 0x00)
        fakeDataSource.incoming.emit(badPacket)

        val devices = repository.observeDevices().first()
        val device1 = devices.first { it.id == 1 }
        assertEquals(DeviceStatus.NORMAL, device1.status)

        val events = repository.observeEvents().first()
        assertEquals(0, events.size)
    }

    @Test
    fun startMonitoring_databaseFailureDoesNotKillUdpListener() = runTest {
        val testScope = TestScope(UnconfinedTestDispatcher(testScheduler))
        val repository = SecurityRepositoryImpl(
            udpPacketDataSource = fakeDataSource,
            packetParser = parser,
            securityEventDao = fakeDao,
            scope = testScope,
            timeProvider = { 5000L },
        )

        repository.startMonitoring()

        // 1. First packet encounters database failure
        fakeDao.shouldThrowOnInsert = true
        val alarmPacket1 = byteArrayOf(0xAA.toByte(), 0x00, 0x01, 0x01, 0x01, 0xAD.toByte())
        fakeDataSource.incoming.emit(alarmPacket1)

        // 2. Database recovers, second packet is sent
        fakeDao.shouldThrowOnInsert = false
        val alarmPacket2 = byteArrayOf(0xAA.toByte(), 0x00, 0x02, 0x02, 0x01, 0xAF.toByte()) // Zone 2 Motion Alarm
        fakeDataSource.incoming.emit(alarmPacket2)

        val devices = repository.observeDevices().first()
        val device2 = devices.first { it.id == 2 }
        assertEquals(DeviceStatus.ALARM, device2.status)

        val events = repository.observeEvents().first()
        assertEquals(1, events.size)
        assertEquals(2, events[0].deviceId)
    }
}
