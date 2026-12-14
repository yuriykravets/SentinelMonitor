package com.partitionsoft.sentinelmonitor.data.network

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketException

class AndroidUdpPacketDataSource(
    private val port: Int = 9876,
    private val bufferSize: Int = 256,
) : UdpPacketDataSource {

    override suspend fun sendPacket(bytes: ByteArray, host: String, targetPort: Int) {
        withContext(Dispatchers.IO) {
            val socket = DatagramSocket()
            try {
                val address = InetAddress.getByName(host)
                val packet = DatagramPacket(bytes, bytes.size, address, targetPort)
                socket.send(packet)
            } finally {
                socket.close()
            }
        }
    }

    override fun receivePackets(): Flow<ByteArray> = callbackFlow {
        val socket = DatagramSocket(port)

        val readerJob = launch(Dispatchers.IO) {
            val buffer = ByteArray(bufferSize)
            try {
                while (isActive && !socket.isClosed) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    socket.receive(packet)
                    val receivedBytes = packet.data.copyOfRange(packet.offset, packet.offset + packet.length)
                    trySend(receivedBytes)
                }
            } catch (e: SocketException) {
                // Expected when socket is closed upon flow cancellation
            } catch (e: Exception) {
                if (isActive) {
                    close(e)
                }
            }
        }

        awaitClose {
            try {
                if (!socket.isClosed) {
                    socket.close()
                }
            } catch (_: Exception) {}
            readerJob.cancel()
        }
    }
}

actual fun createUdpPacketDataSource(port: Int): UdpPacketDataSource = AndroidUdpPacketDataSource(port)
