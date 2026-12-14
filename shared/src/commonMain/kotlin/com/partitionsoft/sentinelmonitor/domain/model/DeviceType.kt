package com.partitionsoft.sentinelmonitor.domain.model

enum class DeviceType(val code: Byte) {
    SMOKE(0x01.toByte()),
    MOTION(0x02.toByte()),
    GLASS_BREAK(0x03.toByte());

    companion object {
        fun fromCode(code: Byte): DeviceType? = entries.firstOrNull { it.code == code }
    }
}
