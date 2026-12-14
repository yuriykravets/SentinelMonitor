package com.partitionsoft.sentinelmonitor.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import kotlin.test.Test
import kotlin.test.assertContentEquals

class UdpPacketDataSourceTest {

    @Test
    fun receivePackets_receivesSentUdpDatagram() = runTest {
        val testPort = 19876
        val dataSource = JvmUdpPacketDataSource(port = testPort)
        val expectedBytes = byteArrayOf(0xAA.toByte(), 0x00, 0x01, 0x01, 0x01, 0xAE.toByte())

        // Launch sender in background
        val senderJob = launch(Dispatchers.IO) {
            // Give receiver socket time to bind
            Thread.sleep(100)
            val socket = DatagramSocket()
            try {
                val host = InetAddress.getByName("127.0.0.1")
                val packet = DatagramPacket(expectedBytes, expectedBytes.size, host, testPort)
                socket.send(packet)
            } finally {
                socket.close()
            }
        }

        // Collect the first packet from callbackFlow
        val received = withContext(Dispatchers.IO) {
            dataSource.receivePackets().first()
        }

        senderJob.join()

        assertContentEquals(expectedBytes, received)
    }
}
