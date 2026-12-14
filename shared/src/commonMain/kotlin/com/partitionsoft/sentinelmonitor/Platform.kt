package com.partitionsoft.sentinelmonitor

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
