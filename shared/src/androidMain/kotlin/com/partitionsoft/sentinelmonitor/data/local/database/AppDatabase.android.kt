package com.partitionsoft.sentinelmonitor.data.local.database

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.partitionsoft.sentinelmonitor.AndroidContextHolder
import kotlinx.coroutines.Dispatchers

actual fun createPlatformDatabase(): AppDatabase {
    val context = AndroidContextHolder.context
        ?: throw IllegalStateException("AndroidContextHolder.context must be initialized before creating database")
    val dbFile = context.getDatabasePath("sentinel.db")
    dbFile.parentFile?.mkdirs()
    return Room.databaseBuilder<AppDatabase>(
        context = context,
        name = dbFile.absolutePath,
    )
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .build()
}
