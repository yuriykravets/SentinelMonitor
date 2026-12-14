package com.partitionsoft.sentinelmonitor.data.parser

import com.partitionsoft.sentinelmonitor.domain.model.DeviceStatus
import com.partitionsoft.sentinelmonitor.domain.model.DeviceType
import com.partitionsoft.sentinelmonitor.domain.model.SecurityEvent

sealed class PacketParseException(message: String) : Exception(message) {
    class InvalidLength(actualLength: Int) : PacketParseException("Expected 6 bytes, but got $actualLength")
    class InvalidHeader(actualHeader: Int) : PacketParseException("Expected header 0xAA, but got 0x${actualHeader.toByteHex()}")
    class UnknownDeviceType(code: Byte) : PacketParseException("Unknown device type code: 0x${code.toHex()}")
    class UnknownDeviceStatus(code: Byte) : PacketParseException("Unknown device status code: 0x${code.toHex()}")
    class InvalidChecksum(expected: Int, actual: Int) :
        PacketParseException("Invalid checksum: expected 0x${expected.toByteHex()}, but got 0x${actual.toByteHex()}")
}

private fun Int.toByteHex(): String = (this and 0xFF).toString(16).uppercase().padStart(2, '0')
private fun Byte.toHex(): String = (this.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0')

class PacketParser {

    companion object {
        const val PACKET_SIZE = 6
        const val HEADER_BYTE: Byte = 0xAA.toByte()
    }

    fun parse(bytes: ByteArray, timestamp: Long = 0L): Result<SecurityEvent> = runCatching {
        if (bytes.size != PACKET_SIZE) {
            throw PacketParseException.InvalidLength(bytes.size)
        }

        val header = bytes[0]
        if (header != HEADER_BYTE) {
            throw PacketParseException.InvalidHeader(header.toInt() and 0xFF)
        }

        val calculatedChecksum = calculateChecksum(bytes, 0, 5)
        val packetChecksum = bytes[5].toInt() and 0xFF
        if (packetChecksum != calculatedChecksum) {
            throw PacketParseException.InvalidChecksum(expected = calculatedChecksum, actual = packetChecksum)
        }

        val deviceId = ((bytes[1].toInt() and 0xFF) shl 8) or (bytes[2].toInt() and 0xFF)

        val deviceType = DeviceType.fromCode(bytes[3])
            ?: throw PacketParseException.UnknownDeviceType(bytes[3])

        val status = DeviceStatus.fromCode(bytes[4])
            ?: throw PacketParseException.UnknownDeviceStatus(bytes[4])

        SecurityEvent(
            deviceId = deviceId,
            deviceType = deviceType,
            status = status,
            timestamp = timestamp,
            rawHex = formatHex(bytes),
        )
    }

    fun calculateChecksum(bytes: ByteArray, offset: Int = 0, length: Int = 5): Int {
        var sum = 0
        for (i in offset until offset + length) {
            sum += bytes[i].toInt() and 0xFF
        }
        return sum % 256
    }

    fun buildPacket(deviceId: Int, type: DeviceType, status: DeviceStatus): ByteArray {
        val packet = ByteArray(PACKET_SIZE)
        packet[0] = HEADER_BYTE
        packet[1] = ((deviceId shr 8) and 0xFF).toByte()
        packet[2] = (deviceId and 0xFF).toByte()
        packet[3] = type.code
        packet[4] = status.code
        packet[5] = calculateChecksum(packet, 0, 5).toByte()
        return packet
    }

    fun formatHex(bytes: ByteArray): String =
        bytes.joinToString(" ") { (it.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0') }
}
