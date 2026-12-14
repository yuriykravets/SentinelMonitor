package com.partitionsoft.sentinelmonitor.data.network

import kotlinx.coroutines.flow.Flow

interface UdpPacketDataSource {
    fun receivePackets(): Flow<ByteArray>
    suspend fun sendPacket(bytes: ByteArray, host: String = "127.0.0.1", targetPort: Int = 9876)
}

expect fun createUdpPacketDataSource(port: Int = 9876): UdpPacketDataSource
