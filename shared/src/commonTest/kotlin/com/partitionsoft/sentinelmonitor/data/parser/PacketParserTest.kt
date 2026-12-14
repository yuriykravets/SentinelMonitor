package com.partitionsoft.sentinelmonitor.data.parser

import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class PacketParserTest {

    private val parser = PacketParser()

    @Test
    fun parse_validPacket_returnsCorrectSecurityEvent() {
        // AA 00 2A 01 01 D6
        // Device ID = 0x002A = 42, Type = SMOKE (0x01), Status = ALARM (0x01), Checksum = 0xD6 (170+0+42+1+1=214=0xD6)
        val rawPacket = byteArrayOf(
            0xAA.toByte(),
            0x00.toByte(),
            0x2A.toByte(),
            0x01.toByte(),
            0x01.toByte(),
            0xD6.toByte(),
        )

        val result = parser.parse(rawPacket, timestamp = 1700000000000L)

        assertTrue(result.isSuccess, "Expected successful parsing, but got: ${result.exceptionOrNull()}")
        val event = result.getOrThrow()
        assertEquals(42, event.deviceId)
        assertEquals(DeviceType.SMOKE, event.deviceType)
        assertEquals(DeviceStatus.ALARM, event.status)
        assertEquals(1700000000000L, event.timestamp)
        assertEquals("AA 00 2A 01 01 D6", event.rawHex)
    }

    @Test
    fun parse_validPacketWithNormalStatus_returnsCorrectEvent() {
        // AA 01 02 02 00 AE
        // Device ID = 0x0102 = 258, Type = MOTION (0x02), Status = NORMAL (0x00)
        // Sum = 170 + 1 + 2 + 2 + 0 = 175 = 0xAF? Wait: 170 + 1 + 2 + 2 + 0 = 175 = 0xAF
        val rawPacket = byteArrayOf(
            0xAA.toByte(),
            0x01.toByte(),
            0x02.toByte(),
            0x02.toByte(),
            0x00.toByte(),
            0xAF.toByte(),
        )

        val result = parser.parse(rawPacket, timestamp = 1000L)

        assertTrue(result.isSuccess)
        val event = result.getOrThrow()
        assertEquals(258, event.deviceId)
        assertEquals(DeviceType.MOTION, event.deviceType)
        assertEquals(DeviceStatus.NORMAL, event.status)
    }

    @Test
    fun parse_invalidLength_failsWithInvalidLengthException() {
        val shortPacket = byteArrayOf(0xAA.toByte(), 0x00.toByte())
        val result = parser.parse(shortPacket)

        assertTrue(result.isFailure)
        assertIs<PacketParseException.InvalidLength>(result.exceptionOrNull())
    }

    @Test
    fun parse_invalidHeader_failsWithInvalidHeaderException() {
        val badHeaderPacket = byteArrayOf(
            0xBB.toByte(),
            0x00.toByte(),
            0x2A.toByte(),
            0x01.toByte(),
            0x01.toByte(),
            0xD7.toByte(),
        )
        val result = parser.parse(badHeaderPacket)

        assertTrue(result.isFailure)
        assertIs<PacketParseException.InvalidHeader>(result.exceptionOrNull())
    }

    @Test
    fun parse_invalidChecksum_failsWithInvalidChecksumException() {
        val badChecksumPacket = byteArrayOf(
            0xAA.toByte(),
            0x00.toByte(),
            0x2A.toByte(),
            0x01.toByte(),
            0x01.toByte(),
            0x00.toByte(), // Incorrect checksum
        )
        val result = parser.parse(badChecksumPacket)

        assertTrue(result.isFailure)
        assertIs<PacketParseException.InvalidChecksum>(result.exceptionOrNull())
    }

    @Test
    fun parse_unknownDeviceType_failsWithUnknownDeviceTypeException() {
        // Unknown type 0x99
        val bytes = byteArrayOf(
            0xAA.toByte(),
            0x00.toByte(),
            0x01.toByte(),
            0x99.toByte(),
            0x00.toByte(),
            0x00.toByte(),
        )
        // Checksum: (170 + 0 + 1 + 153 + 0) % 256 = 324 % 256 = 68 = 0x44
        bytes[5] = 0x44.toByte()

        val result = parser.parse(bytes)

        assertTrue(result.isFailure)
        assertIs<PacketParseException.UnknownDeviceType>(result.exceptionOrNull())
    }

    @Test
    fun parse_unknownDeviceStatus_failsWithUnknownDeviceStatusException() {
        // Unknown status 0x77
        val bytes = byteArrayOf(
            0xAA.toByte(),
            0x00.toByte(),
            0x01.toByte(),
            0x01.toByte(),
            0x77.toByte(),
            0x00.toByte(),
        )
        // Checksum: (170 + 0 + 1 + 1 + 119) % 256 = 291 % 256 = 35 = 0x23
        bytes[5] = 0x23.toByte()

        val result = parser.parse(bytes)

        assertTrue(result.isFailure)
        assertIs<PacketParseException.UnknownDeviceStatus>(result.exceptionOrNull())
    }
}
