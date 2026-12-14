package com.partitionsoft.sentinelmonitor.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.partitionsoft.sentinelmonitor.data.local.entity.EventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityEventDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: EventEntity): Long

    @Query("SELECT * FROM events ORDER BY timestamp DESC, id DESC LIMIT 50")
    fun observeLatestEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY timestamp DESC, id DESC")
    suspend fun getAllEvents(): List<EventEntity>

    @Query("DELETE FROM events")
    suspend fun clearAll()
}
