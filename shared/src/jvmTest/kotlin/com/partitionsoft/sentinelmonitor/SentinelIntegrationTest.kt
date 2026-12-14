package com.partitionsoft.sentinelmonitor

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.partitionsoft.sentinelmonitor.data.local.database.AppDatabase
import com.partitionsoft.sentinelmonitor.data.network.JvmUdpPacketDataSource
import com.partitionsoft.sentinelmonitor.data.parser.PacketParser
import com.partitionsoft.sentinelmonitor.data.repository.SecurityRepositoryImpl
import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.presentation.MonitoringViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertEquals

class SentinelIntegrationTest {

    private fun buildPacket(deviceId: Int, typeCode: Byte, statusCode: Byte): ByteArray {
        val packet = ByteArray(6)
        packet[0] = 0xAA.toByte()
        packet[1] = ((deviceId shr 8) and 0xFF).toByte()
        packet[2] = (deviceId and 0xFF).toByte()
        packet[3] = typeCode
        packet[4] = statusCode

        var sum = 0
        for (i in 0..4) {
            sum += packet[i].toInt() and 0xFF
        }
        packet[5] = (sum % 256).toByte()
        return packet
    }

    @Test
    fun endToEnd_simulatorPacketUpdatesRoomAndViewModelState() = runBlocking {
        val testPort = 19888
        val db = Room.inMemoryDatabaseBuilder<AppDatabase>()
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()

        val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val udpSource = JvmUdpPacketDataSource(port = testPort)
        val parser = PacketParser()
        val repository = SecurityRepositoryImpl(
            udpPacketDataSource = udpSource,
            packetParser = parser,
            securityEventDao = db.securityEventDao(),
            scope = appScope,
        )

        val viewModel = MonitoringViewModel(repository)

        // Launch collector for StateFlow
        val collectJob = launch(Dispatchers.IO) {
            viewModel.uiState.collect {}
        }

        // Wait for socket to bind
        delay(150)

        // Send ALARM packet from simulator helper
        val senderSocket = DatagramSocket()
        val host = InetAddress.getByName("127.0.0.1")
        val alarmBytes = buildPacket(deviceId = 1, typeCode = 0x01.toByte(), statusCode = 0x01.toByte())
        val alarmDatagram = DatagramPacket(alarmBytes, alarmBytes.size, host, testPort)
        senderSocket.send(alarmDatagram)

        // Await state update with timeout
        withTimeout(3000) {
            viewModel.uiState.first { state ->
                state.devices.any { it.id == 1 && it.status == DeviceStatus.ALARM } &&
                    state.recentEvents.isNotEmpty()
            }
        }

        val stateAfterAlarm = viewModel.uiState.value
        assertEquals(1, stateAfterAlarm.activeAlarmCount)
        assertEquals(DeviceStatus.ALARM, stateAfterAlarm.devices.first { it.id == 1 }.status)
        assertEquals(1, stateAfterAlarm.recentEvents.size)

        // Send NORMAL packet to clear alarm
        val normalBytes = buildPacket(deviceId = 1, typeCode = 0x01.toByte(), statusCode = 0x00.toByte())
        val normalDatagram = DatagramPacket(normalBytes, normalBytes.size, host, testPort)
        senderSocket.send(normalDatagram)

        withTimeout(3000) {
            viewModel.uiState.first { state ->
                state.devices.any { it.id == 1 && it.status == DeviceStatus.NORMAL } &&
                    state.recentEvents.size == 2
            }
        }

        val stateAfterNormal = viewModel.uiState.value
        assertEquals(0, stateAfterNormal.activeAlarmCount)
        assertEquals(DeviceStatus.NORMAL, stateAfterNormal.devices.first { it.id == 1 }.status)
        assertEquals(2, stateAfterNormal.recentEvents.size)

        senderSocket.close()
        collectJob.cancel()
        db.close()
    }
}
