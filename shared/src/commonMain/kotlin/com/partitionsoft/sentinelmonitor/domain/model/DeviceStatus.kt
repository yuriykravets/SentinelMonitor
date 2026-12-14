package com.partitionsoft.sentinelmonitor.domain.model

enum class DeviceStatus(val code: Byte) {
    NORMAL(0x00.toByte()),
    ALARM(0x01.toByte());

    companion object {
        fun fromCode(code: Byte): DeviceStatus? = entries.firstOrNull { it.code == code }
    }
}
