package com.emy.botserver.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [BotEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun botDao(): BotDao
}
