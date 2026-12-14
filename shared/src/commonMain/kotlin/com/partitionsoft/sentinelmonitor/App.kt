package com.partitionsoft.sentinelmonitor

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.partitionsoft.sentinelmonitor.di.appModule
import com.partitionsoft.sentinelmonitor.presentation.MonitoringScreen
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
fun App() {
    KoinApplication(
        configuration = koinConfiguration {
            modules(appModule)
        },
    ) {
        MaterialTheme(colorScheme = darkColorScheme()) {
            MonitoringScreen()
        }
    }
}
