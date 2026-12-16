package com.emy.botserver.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BotDao {
    @Query("SELECT * FROM bots ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<BotEntity>>

    @Query("SELECT * FROM bots WHERE id = :id")
    suspend fun get(id: Long): BotEntity?

    @Insert suspend fun insert(bot: BotEntity): Long
    @Update suspend fun update(bot: BotEntity)
    @Query("DELETE FROM bots WHERE id = :id") suspend fun delete(id: Long)
}
