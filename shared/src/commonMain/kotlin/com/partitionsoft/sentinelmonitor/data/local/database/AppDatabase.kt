package com.partitionsoft.sentinelmonitor.data.local.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import com.partitionsoft.sentinelmonitor.data.local.dao.SecurityEventDao
import com.partitionsoft.sentinelmonitor.data.local.entity.EventEntity

@Database(entities = [EventEntity::class], version = 1, exportSchema = false)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun securityEventDao(): SecurityEventDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

expect fun createPlatformDatabase(): AppDatabase
