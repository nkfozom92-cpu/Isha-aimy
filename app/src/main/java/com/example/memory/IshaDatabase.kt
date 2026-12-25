package com.example.memory

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MemoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class IshaDatabase : RoomDatabase() {
    abstract fun memoryDao(): MemoryDao

    companion object {
        private const val DB_NAME = "isha_memory.db"

        @Volatile
        private var instance: IshaDatabase? = null

        fun getInstance(context: Context): IshaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    IshaDatabase::class.java,
                    DB_NAME
                ).build().also { instance = it }
            }
        }
    }
}
