package com.partitionsoft.sentinelmonitor.simulator

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.random.Random

data class SimulatedDevice(
    val id: Int,
    val typeCode: Byte,
    val name: String,
)

fun buildPacket(deviceId: Int, typeCode: Byte, statusCode: Byte): ByteArray {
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

fun formatHex(bytes: ByteArray): String =
    bytes.joinToString(" ") { (it.toInt() and 0xFF).toString(16).uppercase().padStart(2, '0') }

fun main() {
    val port = 9876
    val host = InetAddress.getByName("127.0.0.1")
    val socket = DatagramSocket()

    val devices = listOf(
        SimulatedDevice(id = 1, typeCode = 0x01.toByte(), name = "Smoke Detector (Zone 1)"),
        SimulatedDevice(id = 2, typeCode = 0x02.toByte(), name = "Motion Detector (Lobby)"),
        SimulatedDevice(id = 3, typeCode = 0x03.toByte(), name = "Glass Break Detector (Office)"),
    )

    println("==================================================")
    println("Sentinel Monitor — Device Simulator Started")
    println("Target: $host:$port")
    println("Simulating ${devices.size} security devices. Press Ctrl+C to stop.")
    println("==================================================")

    var tick = 0
    Runtime.getRuntime().addShutdownHook(Thread {
        println("\nStopping Device Simulator...")
        socket.close()
    })

    try {
        while (!socket.isClosed) {
            tick++
            // Pick a device
            val device = devices[(tick - 1) % devices.size]

            // Trigger alarm periodically (e.g. every 5th event for that device) or normal
            val isAlarm = Random.nextInt(100) < 25
            val statusCode: Byte = if (isAlarm) 0x01.toByte() else 0x00.toByte()
            val statusName = if (isAlarm) "ALARM" else "NORMAL"

            val rawBytes = buildPacket(device.id, device.typeCode, statusCode)
            val packet = DatagramPacket(rawBytes, rawBytes.size, host, port)
            socket.send(packet)

            println("[TICK #$tick] Sent -> ID: ${device.id} (${device.name}) | Status: $statusName | HEX: [${formatHex(rawBytes)}]")

            Thread.sleep(2000L)
        }
    } catch (_: InterruptedException) {
        println("Simulator interrupted.")
    } finally {
        if (!socket.isClosed) {
            socket.close()
        }
    }
}
