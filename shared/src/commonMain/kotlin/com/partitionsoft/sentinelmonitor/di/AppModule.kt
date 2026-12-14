package com.partitionsoft.sentinelmonitor.di

import com.partitionsoft.sentinelmonitor.data.local.dao.SecurityEventDao
import com.partitionsoft.sentinelmonitor.data.local.database.AppDatabase
import com.partitionsoft.sentinelmonitor.data.local.database.createPlatformDatabase
import com.partitionsoft.sentinelmonitor.data.network.UdpPacketDataSource
import com.partitionsoft.sentinelmonitor.data.network.createUdpPacketDataSource
import com.partitionsoft.sentinelmonitor.data.parser.PacketParser
import com.partitionsoft.sentinelmonitor.data.repository.SecurityRepositoryImpl
import com.partitionsoft.sentinelmonitor.domain.repository.SecurityRepository
import com.partitionsoft.sentinelmonitor.presentation.MonitoringViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val appModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single { PacketParser() }
    single<UdpPacketDataSource> { createUdpPacketDataSource() }
    single<AppDatabase> { createPlatformDatabase() }
    single<SecurityEventDao> { get<AppDatabase>().securityEventDao() }
    single<SecurityRepository> {
        SecurityRepositoryImpl(
            udpPacketDataSource = get(),
            packetParser = get(),
            securityEventDao = get(),
            scope = get(),
        )
    }
    viewModelOf(::MonitoringViewModel)
}
