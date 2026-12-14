package com.partitionsoft.sentinelmonitor

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState

fun main() = application {
    val windowState = rememberWindowState(width = 960.dp, height = 720.dp)
    Window(
        onCloseRequest = ::exitApplication,
        state = windowState,
        title = "Sentinel Monitor",
    ) {
        App()
    }
}
